# Arsip Implementation Plan — Tahap 11 (`v2.2.0` / `versionCode = 14`): Perbaikan Kontras `BackButton` & Penataan Layout UI Material 3

> **DESIGNATED APPROVER:** Yogi Ario (`@useripx`)  
> **STATUS:** `APPROVED & COMPLETED` (07 Desember 2026)  
> **CAKUPAN:** Murni layer `ui/` (`ui/components/VelaBackButton.kt` & 12 layar di `ui/screen/`) — **0 perubahan pada ViewModel, Repository, maupun Database.**

## Ringkasan Pelaksanaan
1. **Komponen `VelaBackButton` (`ui/components/VelaBackButton.kt`):**
   - Area sentuh penuh `48.dp × 48.dp`, container `RoundedCornerShape(12.dp)` `40.dp` berwarna biru tegas (`#0058BE` Light / `#2170E4` Dark) dengan ikon `ArrowBack` putih `#FFFFFF` (WCAG AA/AAA).
   - Dipasang seragam pada ke-11 layar (`EditImageScreen`, `PdfViewerEditorScreen`, `OcrPreviewScreen`, `DocumentSummaryScreen`, `AskVelaScreen`, `ArchiveSearchScreen`, `HistoryScreen`, `ImageToPdfScreen`, `MergePdfScreen`, `PdfToImageScreen`, `SettingsScreen`).
2. **Penataan Layout, Spacing, Alignment & Insets:**
   - Dialog pasca-scan `DashboardScreen`: ditata menjadi tombol utama penuh + 2 baris 2-kolom seimbang (`Buka PDF` / `Edit PDF` & `Edit OCR` / `Ubah Nama`).
   - `EditImageScreen`: tombol `Simpan & Terapkan` dipindah ke `bottomBar` tetap (`navigationBarsPadding().imePadding()`), bobot `Ringkasan AI` & `Edit OCR` diseimbangkan (`weight(1f)`).
   - `HistoryScreen`: baris atas `HistoryItemCard` difokuskan penuh untuk ikon & nama file, aksi sekunder dipindah ke `FlowRow` `AssistChip` rapi.
   - Penyeragaman tipografi header (`titleLarge`) dan kelengkapan `navigationBarsPadding()` pada seluruh daftar (`HistoryScreen`, `ArchiveSearchScreen`, `DocumentSummaryScreen`, `AskVelaScreen`, `SettingsScreen`).
