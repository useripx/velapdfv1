# Implementation Plan — Tahap 05 Selesai: Siap Uji Perangkat Fisik & Persiapan Rilis (`v1.7.0`)

> **STATUS:** **IMPLEMENTASI TAHAP 05 SELESAI** (`feature/05_auto_archive_dan_content_search`) — Menunggu UAT / perintah **`buatkan rilis`** bila ingin merilis **`v1.7.0`**.  
> **VERSI BASIS:** `v1.6.0` (`versionCode = 6`) $\rightarrow$ Target Berikutnya (opsional): `v1.7.0` (`versionCode = 7`)  
> **TANGGAL:** 02/12/2026

---

## Ringkasan Hasil Tahap 05

1. **Basis Pengetahuan 6 Kategori (`document_ontology.json` & `production_rules.json`):** `RULE_17` (`EvaluasiAsesmen`, prioritas 8), `RULE_18` (`IdentitasSertifikat`, prioritas 8), `RULE_19` (`PerangkatPembelajaran`, prioritas 7) tanpa regresi pada `SK-01..05`.
2. **Pengarsipan Otomatis (`ArchiveCategoryMapper` & `AutoArchiveManager`):** Penyimpanan salinan luring ke `Documents/VelaPDF/<Kategori>/` (`MediaStore.Files` API 29+ & `Environment.DIRECTORY_DOCUMENTS` API 26–28, tanpa `MANAGE_EXTERNAL_STORAGE`).
3. **Pencarian Berbasis Isi (`Room @Fts4`, `MIGRATION_2_3`, & `ContentSearchManager`):** `AppDatabase` v3, indeks FTS4 pada teks bersih OCR/iText7 & metadata, *match snippet*, serta deteksi *Broken URI* + pembersihan entri yatim.
4. **Integrasi UI & Verifikasi:** Badge `Arsip Luring` di `DocumentSummaryScreen.kt`, pencarian isi + `"Buka Berkas Arsip"` + dialog *Broken URI* di `AskVelaScreen.kt`, **31/31 unit test PASS**, **0 lint error / 0 warning**, dan bukti emulator *Airplane Mode ON* di `aturan/Docs/Evidence/SS/valid/tahap5/`.
