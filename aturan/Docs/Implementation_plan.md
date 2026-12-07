# Implementation Plan Aktif — Tahap 11 (`v2.2.0` / `versionCode = 14`): Perbaikan Kontras `BackButton` & Penataan Layout UI Material 3

> **DESIGNATED APPROVER:** Yogi Ario (`@useripx`)  
> **STATUS:** `APPROVED & COMPLETED — RELEASED v2.2.0`  
> **TANGGAL:** 07 Desember 2026  
> **CAKUPAN:** Murni layer `ui/` (`ui/components/`, `ui/screen/`) — **0 perubahan pada ViewModel, Repository, maupun Database.**

---

## 1. Tujuan & Analisis Kondisi Saat Ini

1. **Kontras Tombol Kembali (`Back Button`):**
   - Ke-11 layar ber-`TopAppBar` (`EditImageScreen`, `PdfViewerEditorScreen`, `OcrPreviewScreen`, `DocumentSummaryScreen`, `AskVelaScreen`, `ArchiveSearchScreen`, `HistoryScreen`, `ImageToPdfScreen`, `MergePdfScreen`, `PdfToImageScreen`, `SettingsScreen`) masih memakai `IconButton` polos tanpa latar belakang sehingga kurang kontras, terutama pada Dark Mode maupun latar terang.
2. **Kerapian Layout (Spacing, Alignment & Insets):**
   - Dialog pasca-scan di `DashboardScreen` menumpuk 3 `TextButton` dalam satu baris sempit.
   - `EditImageScreen` belum memisahkan tombol utama `Simpan & Terapkan` ke `bottomBar` ber-`navigationBarsPadding`, dan lebar tombol `Ringkasan AI` / `Edit OCR` belum seimbang.
   - `HistoryItemCard` (`HistoryScreen`) menumpuk 3 tombol ikon di kanan judul sehingga ruang nama file menjadi sempit; beberapa `LazyColumn` (`HistoryScreen`, `ArchiveSearchScreen`, `DocumentSummaryScreen`, `SettingsScreen`) belum memiliki ruang bawah aman terhadap *navigation bar* sistem.
   - Ukuran tipografi judul `TopAppBar` di layar utilitas lama (`headlineMedium`) belum seragam dengan layar baru (`titleLarge`).

<!-- KOMENTAR YOGI ARIO (Bagian 1): -->

---

## 2. Pilihan Desain `VelaBackButton`

- **Opsi A *(Rekomendasi)***: `RoundedCornerShape(12.dp)` (ukuran sentuh `48.dp`, container visual `40.dp`, biru `#0058BE` pada Light Mode & `#2170E4` pada Dark Mode, ikon `ArrowBack` putih `#FFFFFF` dengan rasio kontras tinggi WCAG AA/AAA). Selaras dengan sudut membulat kartu & ikon fitur VelaPDF.
- **Opsi B**: `CircleShape` dengan ukuran & warna kontras yang sama.

<!-- KOMENTAR YOGI ARIO (Bagian 2): -->

---

## 3. Rincian Perubahan Berkas (Murni Layer `ui/`)

1. **`ui/components/VelaBackButton.kt` *(Baru)*:** Komponen tombol kembali reusable kontras tinggi dengan *touch target* minimal `48.dp`.
2. **`ui/screen/DashboardScreen.kt`:** Perapian tata letak tombol aksi pada dialog *Hasil Pindai Tersimpan*.
3. **`ui/screen/EditImageScreen.kt`, `PdfViewerEditorScreen.kt`, `OcrPreviewScreen.kt`:** Pemasangan `VelaBackButton`, pemindahan tombol simpan `EditImageScreen` ke `bottomBar` ber-`navigationBarsPadding().imePadding()`, serta penyeragaman jarak antar kontrol (`12.dp`–`16.dp`).
4. **`ui/screen/HistoryScreen.kt`, `ArchiveSearchScreen.kt`, `DocumentSummaryScreen.kt`, `AskVelaScreen.kt`:** Pemasangan `VelaBackButton`, penataan ulang baris aksi `HistoryItemCard`, dan penambahan padding bawah aman (`navigationBars`) pada `LazyColumn`.
5. **`ui/screen/ImageToPdfScreen.kt`, `MergePdfScreen.kt`, `PdfToImageScreen.kt`, `SettingsScreen.kt`:** Pemasangan `VelaBackButton`, penyeragaman tipografi judul `TopAppBar` (`titleLarge`), dan kelengkapan `navigationBarsPadding`.

<!-- KOMENTAR YOGI ARIO (Bagian 3): -->

---

## 4. Verifikasi & Rilis Otomatis `v2.2.0` (Setelah Disetujui)

- Bump ke `versionCode = 14` / `versionName = "2.2.0"` + changelog *What's New* `v2.2.0`.
- Jalankan `./gradlew testDebugUnitTest` (`40/40` PASS), `./gradlew lintDebug` (`0` error/warning), `./gradlew assembleDebug`, dan `./gradlew assembleRelease`.
- Ekspor APK + SHA-256 ke `release/`, arsipkan rencana ke `aturan/Docs/Implementation_plan/11_tahap11_Implementation_plan_ui_backbutton_dan_layout.md`, commit ke `develop`, merge bersih ke `main` (`FORBIDDEN_FILES_ON_MAIN=0`), tag `v2.2.0`, dan push ke `origin`.
