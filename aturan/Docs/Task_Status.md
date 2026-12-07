# Task & Progress Tracker — VelaPDF (`com.njagakneai.velapdf`)

> **DESIGNATED APPROVER:** Yogi Ario (`@useripx`)  
> **AGEN PENGEMBANG:** Carl (`AGT-PRD-DEV-001`)  
> **BRANCH AKTIF:** `develop` *(Tahap 03 + Hotfix UI dirilis ke `v1.5.0`; menunggu persetujuan `Proceed` Implementation Plan Tahap 04)*  
> **TERAKHIR DIPERBARUI:** 2026-11-12 11:00 WIB

---

## Ringkasan Progres Lintas Tahap

| Tahap | Deskripsi Pekerjaan | Branch | Status | Progres |
| :---: | :--- | :--- | :---: | :---: |
| **Tahap 00** | Penyelarasan Aturan (`aturan/`), Sterilisasi Legacy Stub (`DEF-LEG-004`), & Fix 2 Lint Error (`DEF-LEG-009`) | `develop` | **COMPLETED** | 100% |
| **Tahap 01** | Implementasi Pipeline OCR Luring + 4-JSON (`NLP + SPO + Ontologi + Rules`) + Menu `ASK Vela` + Room DB `v2` + Ekspor PDF + `aturan/simpan/tahap1.md` | `develop` & `main` (`v1.4.0`) | **RELEASED (`v1.4.0`)** | 100% |
| **Tahap 02** | Perbaikan Celah `A–D`, Pencarian & Hapus Massal Riwayat, Benchmark 17 PDF Offline Emulator + Profiling Memori, 15 Screenshot UI, UAT Infinix Note 30 (`"buatkan rilis"`), & `aturan/simpan/tahap2.md` | `develop` & `main` (`v1.4.0`) | **RELEASED (`v1.4.0`)** | 100% |
| **Tahap 03** | Polish Kontras UI (`[OBS-UI-001]`), Pemadatan Surat Pendek (`[OBS-NLP-001]`), Hybrid `iText7` + ML Kit Fallback (`Paket 1B` + `AndroidSafeXmlParserFactory`), Benchmark Emulator (`29.467s`), UAT Infinix Note 30, & Hotfix `fix/pdf-to-image-overlap-and-history-back` | `develop` & `main` (`v1.5.0`) | **RELEASED (`v1.5.0`)** | 100% |
| **Tahap 04** | Finalisasi Skripsi Bab IV (Black-Box, SUS & Opsional Benchmark USB ARM64), Audit Utilitas Legacy Opsional, & Persiapan Rilis Akhir (`v1.6.0`) | Menunggu `Proceed` | **PROPOSED (Plan Ready)** | 0% *(Total Proyek ~90%)* |

---

## Rincian Paket Kerja Tahap 03

| Paket | Deliverables | Bukti Verifikasi | Status |
| :---: | :--- | :--- | :---: |
| **Paket 1** | Fix kontras ikon `AskVelaScreen`, pill progress `AnalysisProgressOverlay`, hero card & pill kompresi `DocumentSummaryScreen`, placeholder pencarian ringkas, serta kompresi adaptif dokumen `< 220` kata (`FactBasedSummarizer.kt`). | `FactBasedSummarizerTest` (`4/4` PASS), 7 PNG UI [`tahap3/`](Evidence/SS/valid/tahap3/01_ask_vela_empty_fixed.png), `SK-01` `49.4%` (`154 -> 78` kata) | **PASS** |
| **Paket 1B** | Ekstraksi teks PDF native hibrida via **iText7 `PdfTextExtractor`** + fallback otomatis halaman scan ke ML Kit OCR (`MlKitRepository`), pembersihan teks & pengurutan blok kolom spasial (`TextExtractionCleaner`, `NlpTextPreprocessor`), serta `AndroidSafeXmlParserFactory` (`XmlProcessorCreator`) agar bebas error `setXIncludeAware` di Android runtime. | `TextExtractionCleanerAndPdfExtractorTest` (`5/5` PASS), total `26/26` unit test PASS, `lintDebug` `0 errors`, benchmark 17 PDF offline turun **11.7x** (`344.329s` -> **`29.467s`**), [`benchmark_results_tahap3.csv`](../alatuji/05_spesifikasi_testbed/benchmark_results_tahap3.csv) | **PASS** |
| **Paket 2** | Pengujian APK di emulator offline (**selesai**) + UAT langsung HP fisik **Infinix Note 30** (*Airplane Mode ON* — dikonfirmasi `"oke sudah work"` beserta hotfix UI `PdfToImageScreen` & `HistoryScreen`). | 3 PNG [`fix/`](Evidence/SS/valid/fix/01_history_back_button.png) + [`Checklist_Uji_HP_Infinix_Note30.md`](Checklist_Uji_HP_Infinix_Note30.md) *(5 item opsional/detail tersisa lanjut Tahap 04)* | **PASS (UAT Rilis)** |
| **Paket 3** | Rilis **`v1.5.0` (`versionCode = 5`)** (`develop` + `main` bersih + tag `v1.5.0`), [`Release_Notes_v1.5.0.md`](Release_Notes_v1.5.0.md), arsip [`03_tahap03...md`](Implementation_plan/03_tahap03_Implementation_plan_uji_perangkat_fisik_dan_polish.md), [`aturan/simpan/tahap3.md`](../simpan/tahap3.md), & changelog `06`. | Semua dokumen rilis tersinkron ke `develop` & `main` bersih | **PASS** |

---

## Tindakan Menunggu Uji & Persetujuan Yogi Ario (`@useripx`)

1. Unggah berkas [`VelaPDF-v1.5.0-debug.apk`](../../release/VelaPDF-v1.5.0-debug.apk) pada halaman rilis tag `v1.5.0` di GitHub (`https://github.com/useripx/velapdfv1/releases/new?tag=v1.5.0` bila `gh` CLI belum terpasang).
2. Tinjau **Implementation Plan — Tahap 04** pada `implementation_plan.md` / [`Implementation_plan.md`](Implementation_plan.md) lalu beri komentar/pilih paket kerja atau klik **`Proceed`** untuk memulai eksekusi Tahap 04.
3. Selesaikan 5 butir checklist tersisa (`L51`, `L52`, `L53`, `L62`, `L71`) pada [`Checklist_Uji_HP_Infinix_Note30.md`](Checklist_Uji_HP_Infinix_Note30.md) (dan sambungkan USB HP bila ingin benchmark ARM64 untuk tabel Bab IV).
4. Konfirmasi pencadangan transkrip percakapan hari ini ke `aturan/Docs/chat/riwayat12112026.md`.


---

## Update Status Tahap 04 (`feature/04_finalisasi_bab4_dan_audit_akhir` — 12/11/2026)
- **Status Proyek:** Implementasi & Audit Tahap 04 **SELESAI** (siap UAT final Infinix Note 30 & rilis penutup `v1.6.0`).
- **Paket 4A (Bab IV, Black-Box & SUS):** **DONE** — [`laporan_bab4_hasil_pengujian.md`](../alatuji/06_pemetaan_tugas_akademik/laporan_bab4_hasil_pengujian.md), [`aturan/simpan/tahap4.md`](../simpan/tahap4.md), & [`Panduan_Belajar_Dosen.md`](Panduan_Belajar_Dosen.md).
- **Paket 4B (UAT HP Fisik Manual):** **MENUNGGU UAT YOGI** — 5 poin checklist (`L51, L52, L53, L62, L71`) tetap `[ ]` di [`Checklist_Uji_HP_Infinix_Note30.md`](Checklist_Uji_HP_Infinix_Note30.md); benchmark otomatis ARM64 via USB ADB dicatat belum dijalankan (opsional, tanpa kabel ADB).
- **Paket 4C (Audit UI & Sambungkan Tombol History):** **DONE** — Tombol `History` pada `ImageToPdfScreen`, `MergePdfScreen`, & `PdfToImageScreen` terhubung ke `Screen.History.route`; `.imePadding()` ditambahkan pada `bottomBar` (`ImageToPdfScreen`, `MergePdfScreen`); `26/26` unit test PASS, `0` lint error/warning; bukti emulator tersimpan di `aturan/Docs/Evidence/SS/valid/tahap4/`.
- **Paket 4D Opsi 1 (Panduan `gh` CLI Release APK):** **DONE** — Terdokumentasi pada Bagian `4.5` di `laporan_bab4_hasil_pengujian.md`.


---

## Rilis Penutup `v1.6.0` (`02/12/2026`)
- **Versi Rilis:** `versionCode = 6`, `versionName = "1.6.0"` ([`app/build.gradle.kts`](../../app/build.gradle.kts#L17-L18)).
- **Status Build & Quality Gate:** `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease` **BUILD SUCCESSFUL** (`26/26` unit test PASS, `0` lint errors, `0` lint warnings).
- **Artefak APK Lokal (di-`.gitignore`):**
  - `release/VelaPDF-v1.6.0-debug.apk` (`76.877.045` bytes, SHA256 `F86768650003C5DE541045CBE7FD6072B67958960737917E37D7FF4383475B37`)
  - `release/VelaPDF-v1.6.0-release-unsigned.apk` (`68.282.231` bytes, SHA256 `CF976E50E287198C0AB0659B5076497E6CA0EE1F8375AB0CAD0B5C550A219EA0`)
- **Catatan Upload GitHub Release:** `gh` CLI belum terpasang di mesin lokal sehingga tag `v1.6.0` di-push via `git`, dan file `.apk` dapat dilampirkan langsung ke GitHub Release `v1.6.0` via Web UI atau `gh release create` setelah instalasi `gh`.


---

## Update Status Tahap 05 (`feature/05_auto_archive_dan_content_search` — 02/12/2026)
- **Status Proyek:** Implementasi **Tahap 05 SELESAI** (Pengarsipan Otomatis 6 Folder & Pencarian Berbasis Isi Room FTS4 sesuai [`handoff.md`](handoff/handoff.md)).
- **Tugas 1 (Basis Pengetahuan 6 Kategori):** **DONE** — `document_ontology.json` & `production_rules.json` (`RULE_17..19` + prioritas anti-bentrok).
- **Tugas 2 (`AutoArchiveManager` & `ArchiveCategoryMapper`):** **DONE** — Patuh *Scoped Storage* (`MediaStore.Files` API 29+ & `DIRECTORY_DOCUMENTS` API 26–28, tanpa `MANAGE_EXTERNAL_STORAGE`).
- **Tugas 3 (`ContentSearchManager` & Room `@Fts4`):** **DONE** — `AppDatabase` v3 (`MIGRATION_2_3`), `AnalysisHistoryFtsEntity`, cuplikan kecocokan isi, & deteksi *Broken URI*.
- **Tugas 4 (Integrasi Pipeline, UI, & Verifikasi):** **DONE** — `DocumentAnalysisRepository`, `DocumentSummaryScreen`, `AskVelaScreen`, **31/31 unit test PASS**, **0 lint error/warning**, & bukti emulator *Airplane Mode ON* di `aturan/Docs/Evidence/SS/valid/tahap5/`.


---

## Update Status Tahap 06 (`feature/06_whats_new_dan_changelog` — 02/12/2026)
- **Status Proyek:** Implementasi **Tahap 06 SELESAI** (Pop-up *What's New* 1× setelah update & Menu *Changelog* di Pengaturan).
- **Komponen:** `AppChangelogProvider.kt`, `PreferencesManager.kt` (`LAST_SEEN_VERSION_CODE`), `SettingsViewModel.kt`, `WhatsNewDialog.kt`, `DashboardScreen.kt`, `SettingsScreen.kt`.
- **Verifikasi:** **33 / 33 unit test PASS** (termasuk `AppChangelogProviderTest`), **0 lint error / 0 lint warning**, `assembleDebug` sukses. *(Uji emulator dilewati karena ruang disk C: penuh saat reboot AVD; siap diuji langsung di HP fisik.)*


---

## Update Status Tahap 07 (`feature/07_pencarian_arsip_berbasis_isi` — 03/12/2026)
- **Status Proyek:** Implementasi **Tahap 07 SELESAI** & dirilis ke **`v1.9.0` (`versionCode = 9`)** — Menu & Layar Khusus Pencarian File Berbasis Isi (*Content-Based File Search*).
- **Komponen:** `ArchiveSearchScreen.kt`, `ArchiveSearchViewModel.kt`, `ContentSearchManager.kt` (`filterByCategory`), `DocumentAnalysisRepository.kt`, `DashboardScreen.kt` (ikon Search, kartu aktif *Cari File & Arsip Cerdas*, tab `Cari File`), dan `NavGraph.kt` (`Screen.ArchiveSearch`).
- **Verifikasi:** **34 / 34 unit test PASS** (termasuk uji pencarian isi `"sertifikat"` & `"ktp"` + filter folder di `ContentSearchManagerTest`), **0 lint error / 0 lint warning**, `assembleDebug` & `assembleRelease` sukses.
- **Hotfix UI (`v1.9.1` / `versionCode = 10`):** Perapian label Bottom Navigation Bar (`"Cari File"` -> `"Cari"` dengan `softWrap = false` + `labelSmall`) agar sejajar rapi di tengah tanpa terpotong pada layar ponsel.


---

## Update Status Tahap 08 (`v1.10.0` — 03/12/2026)
- **Status Proyek:** Perbaikan UAT HP fisik + **PDF Viewer & Editor Bawaan (CamScanner-style)** SELESAI & dirilis ke **`v1.10.0` (`versionCode = 11`)**.
- **Perbaikan:** (1) Kontras tombol `Kembali ke Beranda` di `SuccessScreen.kt`, (2) `PdfViewerEditorScreen` + `PdfViewerEditorViewModel` + tombol `Edit PDF` di sebelah `Edit OCR` di `DashboardScreen.kt`, (3) Fix bug arsip hasil scan kamera yang sebelumnya menyimpan JPEG berlabel PDF via `PdfPageBuilder` & `sourcePdfUri`, (4) Dukungan `SelectionContainer` untuk pilih/salin sebagian teks di `DocumentSummaryScreen.kt`.


---

## Update Status Tahap 09 (`v2.0.0` — 07/12/2026)
- **Status Proyek:** Rilis mayor **`v2.0.0` (`versionCode = 12`)** SELESAI — Perbaikan Kritis Persistensi ML Kit Document Scanner, Android Share Target, Urutan Navigasi Tengah `Scan`, Perbaikan Insets Bottom Bar, & *Quote of the Day*.
- **Perubahan:** (1) `ScannedDocumentRepository` + `DocumentScanViewModel` + `FileUriHelper.persistUriToScopedStorage` untuk menyalin URI sementara ML Kit secara permanen ke `Documents/VelaPDF/` pada `Dispatchers.IO` dan langsung mencatatnya ke `HistoryDao`, (2) `HistoryScreen` + `HistoryViewModel` dengan validasi *Broken URI*, buka langsung di `PdfViewerEditorScreen`, serta chip aksi cepat (`ASK Vela`, `Merge PDF`, `PDF to Image`), (3) `navigationBarsPadding().imePadding()` pada `bottomBar` `OcrPreviewScreen` & `PdfViewerEditorScreen` + perbaikan authority `FileProvider` di `PdfPageBuilder.kt`, (4) Urutan tab bawah `Beranda` → `Cari` → `Scan` (tengah) → `ASK Vela` → `Settings`, (5) Android Share Target untuk gambar & PDF + *Quote of the Day* Calvin Butler pada pop-up *What's New* `v2.0.0`.


---

## Update Status Tahap 10 (`v2.1.0` — 07/12/2026)
- **Status Proyek:** Fitur **Rename File** & **Crop/Rotasi Interaktif** SELESAI & dirilis ke **`v2.1.0` (`versionCode = 13`)**.
- **Perubahan:** (1) `FileUriHelper.validateAndNormalizeRename` & `renameDocumentInScopedStorage`, `HistoryDao.updateHistoryNameAndPath`, `ScannedDocumentRepository.renameHistoryDocument`, `RenameFileDialog`, integrasi pada `HistoryScreen` & dialog pasca-scan `DashboardScreen`, (2) `BitmapProcessor.cropAndRotateBitmap`, `EditImageViewModel.applyCropAndRotate`, `InteractiveCropOverlay` + `Putar 90°` + upgrade `SCANNER_MODE_FULL` pada `EditImageScreen`, serta sinkronisasi `rotationDegrees = 0f` pada `ImageToPdfScreen`.


---

## Update Status Tahap 11 (`v2.2.0` — 07/12/2026)
- **Status Proyek:** Perbaikan UI Kontras **`VelaBackButton`** & Penataan Layout Material 3 SELESAI & dirilis ke **`v2.2.0` (`versionCode = 14`)** (murni layer `ui/`, 0 perubahan ViewModel/logika bisnis).
- **Perubahan:** (1) `ui/components/VelaBackButton.kt` (`48dp` touch target, container biru tegas Light `#0058BE` / Dark `#2170E4`, ikon putih) dipasang di 11 layar, (2) Penataan ulang dialog pasca-scan `DashboardScreen`, pemindahan tombol simpan `EditImageScreen` ke `bottomBar` tetap, restrukturisasi kartu `HistoryScreen`, penyeragaman header `titleLarge`, serta kelengkapan `navigationBarsPadding` di seluruh daftar.
