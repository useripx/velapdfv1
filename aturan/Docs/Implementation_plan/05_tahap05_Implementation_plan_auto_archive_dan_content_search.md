# Arsip Implementation Plan — Tahap 05: Pengarsipan Otomatis (*Auto-Archiving*) & Pencarian Berbasis Isi (*Content-Based Search* / Room FTS4)

> **STATUS:** **SELESAI DIIMPLEMENTASIKAN (Diarsipkan ke Tahap 05)**  
> **BRANCH KERJA:** `feature/05_auto_archive_dan_content_search` (berbasis `develop` pasca `v1.6.0`)  
> **TANGGAL PENYELESAIAN:** 02/12/2026

---

## Ringkasan Realisasi Paket Kerja Tahap 05

1. **Tugas 1 — Penyelarasan 6 Kategori Arsip JSON:**
   - Memperbarui `app/src/main/assets/document_ontology.json` dan `app/src/main/assets/production_rules.json` dengan konsep & aturan `RULE_17` (`EvaluasiAsesmen`, prioritas 8), `RULE_18` (`IdentitasSertifikat`, prioritas 8), dan `RULE_19` (`PerangkatPembelajaran`, prioritas 7) agar dokumen gabungan (mis. *"Laporan Hasil Asesmen"*) terselesaikan deterministik ke 6 folder arsip tanpa merusak `SK-01..05`.
2. **Tugas 2 — Pengarsipan Otomatis (`ArchiveCategoryMapper` & `AutoArchiveManager`):**
   - Membuat [`ArchiveCategoryMapper.kt`](../../../app/src/main/java/com/njagakneai/velapdf/domain/archive/ArchiveCategoryMapper.kt) (6 kategori: `Administrasi_Sekolah`, `Perangkat_Pembelajaran`, `Evaluasi_dan_Asesmen`, `Identitas_dan_Sertifikat`, `Laporan_Kegiatan`, `Lainnya`).
   - Membuat [`AutoArchiveManager.kt`](../../../app/src/main/java/com/njagakneai/velapdf/data/archive/AutoArchiveManager.kt) menggunakan **Scoped Storage** (`MediaStore.Files` API 29+ & `Environment.DIRECTORY_DOCUMENTS` API 26–28, tanpa `MANAGE_EXTERNAL_STORAGE`) + penanganan duplikasi nama berkas.
3. **Tugas 3 — Pencarian Berbasis Isi (`Room @Fts4`, `MIGRATION_2_3`, & `ContentSearchManager`):**
   - Menambahkan kolom `cleanedContentText`, `topKeywords`, `archiveCategory`, `archivedUri` di `AnalysisHistoryEntity.kt`, entitas virtual [`AnalysisHistoryFtsEntity.kt`](../../../app/src/main/java/com/njagakneai/velapdf/data/model/AnalysisHistoryFtsEntity.kt), menaikkan `AppDatabase` ke `version = 3` dengan `MIGRATION_2_3` di `DatabaseModule.kt`, serta query `searchByContentFts` di `AnalysisHistoryDao.kt`.
   - Membuat [`ContentSearchManager.kt`](../../../app/src/main/java/com/njagakneai/velapdf/data/search/ContentSearchManager.kt) dengan cuplikan kecocokan isi (*snippet*) dan validasi *Broken URI*.
4. **Tugas 4 — Integrasi Pipeline, UI, & Verifikasi:**
   - Menghubungkan pengarsipan otomatis & penyimpanan konten ke `DocumentAnalysisRepository.kt`, `DocumentAnalysisViewModel.kt`, `DocumentSummaryScreen.kt` (badge `Arsip Luring`), dan `AskVelaScreen.kt` (pencarian FTS4 + cuplikan kecocokan + `"Buka Berkas Arsip"` + dialog pembersihan *Broken URI*).
   - Menambahkan unit test `ArchiveCategoryMapperTest.kt` & `ContentSearchManagerTest.kt` dan memverifikasi di emulator `Tes_untuk_Real_Phone` (`Airplane Mode ON`).
