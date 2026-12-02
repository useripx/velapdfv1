# CATATAN SIDANG & PEMETAAN TAHAP 05: AUTO-ARCHIVING & CONTENT-BASED SEARCH (ROOM FTS4)

> **Tahap:** Tahap 05 (Pengarsipan Otomatis & Pencarian Berbasis Isi 100% Luring)  
> **Branch Kerja:** `feature/05_auto_archive_dan_content_search`  
> **Acuan Proposal:** [`aturan/Docs/handoff/handoff.md`](../Docs/handoff/handoff.md)

---

## 1. Ringkasan Arsitektur Tambahan Tahap 05

1. **Pemetaan 6 Folder Arsip Deterministik (`ArchiveCategoryMapper`):**
   - `Administrasi_Sekolah` (`SK`, `SE`, `SOP`, `Peraturan/Tata Tertib`)
   - `Perangkat_Pembelajaran` (`RPP`, `Modul Ajar`, `Buku Ajar`, `Jurnal`)
   - `Evaluasi_dan_Asesmen` (`Soal`, `Kisi-Kisi`, `Rubrik`, `Hasil Asesmen`)
   - `Identitas_dan_Sertifikat` (`KTP`, `KK`, `Ijazah`, `Sertifikat`)
   - `Laporan_Kegiatan` (`Laporan Kelas/Kinerja/Pertanggungjawaban`)
   - `Lainnya` (*Fallback* aman)
   - Dokumen gabungan seperti *"Laporan Hasil Asesmen"* diselesaikan konsisten oleh prioritas `RULE_17` (`priority: 8`) mengungguli `RULE_08` (`priority: 7`).
2. **Pengarsipan Luring Patuh *Scoped Storage* (`AutoArchiveManager`):**
   - Android 10+ (API 29+): `MediaStore.Files` dengan `RELATIVE_PATH = "Documents/VelaPDF/<Kategori>/"` tanpa izin invasif `MANAGE_EXTERNAL_STORAGE`.
   - Android 8–9 (API 26–28): `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOCUMENTS)/VelaPDF/<Kategori>/`.
   - Penanganan nama duplikat otomatis dengan sufiks timestamp/indeks.
3. **Pencarian Berbasis Isi (`Room @Fts4` & `ContentSearchManager`):**
   - Migrasi database aman `AppDatabase` **`v2 -> v3`** (`MIGRATION_2_3`) menambah kolom `cleanedContentText`, `topKeywords`, `archiveCategory`, `archivedUri` serta tabel virtual `analysis_history_fts` (`USING FTS4`) disertai `rebuild` indeks data lama.
   - Mendukung pencarian isi teks dokumen (mis. mencari `"kalender"` menemukan `SK-01` meski judul berkas tidak memuat kata tersebut), menampilkan *match snippet*, serta mendeteksi *Broken URI* jika file fisik dihapus eksternal.

---

## 2. Tanya Jawab Simulasi Sidang Tambahan (Q43 – Q46)

### Q43 — Mengapa memilih `MediaStore.Files` ketimbang `MANAGE_EXTERNAL_STORAGE` untuk pengarsipan folder?
**Jawaban Inti:** `MANAGE_EXTERNAL_STORAGE` ditolak kebijakan Google Play kecuali untuk aplikasi File Manager/Antivirus dan berisiko privasi tinggi. Dengan `MediaStore.Files` (`RELATIVE_PATH = Documents/VelaPDF/<Kategori>/`), VelaPDF tetap bisa mengorganisir 6 sub-folder rapi di penyimpanan publik Android 10–16 tanpa izin berbahaya tersebut.

### Q44 — Bagaimana cara mengatasi bentrokan kategori pada dokumen gabungan seperti *"Laporan Hasil Asesmen"*?
**Jawaban Inti:** Melalui *priority ordering* pada `production_rules.json` (`RULE_17` `EvaluasiAsesmen` memiliki `priority: 8`, lebih tinggi dari `RULE_08` `LaporanResmi` yang memiliki `priority: 7`) dan urutan evaluasi deterministik pada `ArchiveCategoryMapper.resolveCategory()`.

### Q45 — Mengapa memakai Room `@Fts4` ketimbang query SQL `LIKE '%kata%'` biasa?
**Jawaban Inti:** `LIKE '%...%'` melakukan *full-table scan* yang melambat seiring bertambahnya panjang teks OCR (hingga ribuan karakter per dokumen). `@Fts4` membangun *inverted index* token di SQLite sehingga pencarian isi teks bersih (`cleanedContentText`), kata kunci, dan kategori berjalan instan dalam milidetik secara lokal.

### Q46 — Apa yang terjadi jika pengguna menghapus file PDF arsip langsung dari File Manager bawaan HP?
**Jawaban Inti:** Saat pengguna mengetuk `"Buka Berkas Arsip"`, `ContentSearchManager.isUriAccessible()` memverifikasi ketersediaan berkas melalui `ContentResolver.openFileDescriptor(uri, "r")`. Jika berkas fisik sudah hilang (*Broken URI*), aplikasi tidak crash, melainkan menampilkan dialog informatif dan menawarkan `"Bersihkan Indeks"` untuk menghapus entri yatim dari Room.
