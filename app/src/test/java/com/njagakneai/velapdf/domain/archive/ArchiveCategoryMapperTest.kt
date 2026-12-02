package com.njagakneai.velapdf.domain.archive

import com.njagakneai.velapdf.domain.inference.RuleInferenceEngine
import com.njagakneai.velapdf.domain.model.AssetTextProvider
import com.njagakneai.velapdf.domain.model.ExtractedFact
import com.njagakneai.velapdf.domain.model.FactCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ArchiveCategoryMapperTest {

    @Test
    fun `maps all 6 official archive categories deterministically`() {
        assertEquals(
            ArchiveCategory.ADMINISTRASI_SEKOLAH,
            ArchiveCategoryMapper.resolveCategory("Surat Keputusan (SK)", setOf("RULE_01"))
        )
        assertEquals(
            ArchiveCategory.PERANGKAT_PEMBELAJARAN,
            ArchiveCategoryMapper.resolveCategory("Perangkat Pembelajaran", setOf("RULE_19"))
        )
        assertEquals(
            ArchiveCategory.EVALUASI_DAN_ASESMEN,
            ArchiveCategoryMapper.resolveCategory("Evaluasi & Asesmen", setOf("RULE_17"))
        )
        assertEquals(
            ArchiveCategory.IDENTITAS_DAN_SERTIFIKAT,
            ArchiveCategoryMapper.resolveCategory("Identitas & Sertifikat", setOf("RULE_18"))
        )
        assertEquals(
            ArchiveCategory.LAPORAN_KEGIATAN,
            ArchiveCategoryMapper.resolveCategory("Laporan Resmi / Pertanggungjawaban", setOf("RULE_08"))
        )
        assertEquals(
            ArchiveCategory.LAINNYA,
            ArchiveCategoryMapper.resolveCategory("Dokumen Informatif / Umum", emptySet())
        )
    }

    @Test
    fun `combined document Laporan Hasil Asesmen resolves to Evaluasi_dan_Asesmen without conflict`() {
        val resolved = ArchiveCategoryMapper.resolveCategory(
            detectedDocumentType = "Laporan Resmi / Pertanggungjawaban",
            firedRuleIds = setOf("RULE_08", "RULE_17"),
            textHint = "Laporan Hasil Asesmen Semester Ganjil kelas 7A"
        )
        assertEquals(ArchiveCategory.EVALUASI_DAN_ASESMEN, resolved)
    }

    @Test
    fun `production_rules prioritizes EvaluasiAsesmen RULE_17 over LaporanResmi RULE_08`() = runBlocking {
        val assetsRoot = listOf(
            File("app/src/main/assets"),
            File("src/main/assets")
        ).first { it.exists() }

        val engine = RuleInferenceEngine(AssetTextProvider { fileName ->
            File(assetsRoot, fileName).readText(Charsets.UTF_8)
        })
        val rules = engine.loadRulesFromAsset()
        val facts = listOf(
            ExtractedFact(
                factId = "F1",
                documentId = "doc-comb",
                subject = "Dokumen",
                predicate = "mengindikasikanKonsep",
                objectValue = "EvaluasiAsesmen",
                category = FactCategory.KLASIFIKASI_DOKUMEN,
                sourceSentence = "Laporan Hasil Asesmen Formatif",
                pageNumber = 1
            ),
            ExtractedFact(
                factId = "F2",
                documentId = "doc-comb",
                subject = "Dokumen",
                predicate = "mengindikasikanKonsep",
                objectValue = "LaporanResmi",
                category = FactCategory.KLASIFIKASI_DOKUMEN,
                sourceSentence = "Laporan Hasil Asesmen Formatif",
                pageNumber = 1
            )
        )

        val result = engine.executeForwardChaining("doc-comb", facts, rules)
        val firedOrder = result.inferenceTraces.map { it.firedRuleId }
        val idx17 = firedOrder.indexOf("RULE_17")
        val idx08 = firedOrder.indexOf("RULE_08")
        assertTrue("RULE_17 and RULE_08 should both fire", idx17 >= 0 && idx08 >= 0)
        assertTrue("RULE_17 (priority 8) must fire before RULE_08 (priority 7)", idx17 < idx08)
    }
}
