
# Agent Handoff: Implementasi Fitur Pengarsipan Otomatis & Pencarian Berbasis Isi (VelaPDF)

Dokumen ini adalah panduan teknis bagi **AI Agent Pengembang** untuk melanjutkan implementasi fitur **Pengarsipan Otomatis (*Auto-Archiving*)** dan **Pencarian Berbasis Isi (*Content-Based Search*)** pada aplikasi Android **VelaPDF** agar selaras dengan dokumen proposal skripsi terbaru.

---

## 1. Informasi Lokasi Proyek & Acuan

- **Root Proyek Android:** `C:\Users\yogia\AndroidStudioProjects\VelaPDF`
- **Package Utama:** `com.njagakneai.velapdf`
- **Stack Teknologi:** Kotlin, Jetpack Compose, Clean Architecture + MVVM, Dagger Hilt, Room (SQLite), Coroutines, iText7, Google ML Kit Text Recognition (Latin, Offline).
- **Minimum SDK:** Android 8.0 (API 26); wajib patuh *Scoped Storage* Android 10+ (API 29+).
- **Dokumen Proposal Acuan:** `e:\Dokumen\UNP\Teknik Informatika\Semester 7\Semester 7\Matkul\Seminar Proposal Skripsi\work\Proposal\Revisi\BAB_1_workingv5.docx`

---

## 2. Status Kode Saat Ini (Hasil Inspeksi)

### A. Modul yang Sudah Tersedia & Berjalan

1. **Ekstraksi Teks Hibrida (`data/ocr/MlKitRepository.kt`):**
   - Membaca PDF digital via iText7 (`extractNativePdfPageSafely`) dan otomatis *fallback* per halaman ke `PdfRenderer` + Google ML Kit OCR (luring).
   - Batas sesi default: `DEFAULT_MAX_PAGES_PER_SESSION = 35`, disertai `bitmap.recycle()` di blok `finally`.
2. **Prapemrosesan NLP (`domain/nlp/NlpTextPreprocessor.kt` & `TextExtractionCleaner.kt`):**
   - Memuat `app/src/main/assets/nlp_lexicon_id.json` (712 *stopwords*, 22 kata negasi & modalitas terlindungi, 25 singkatan terlindungi, 8 *sectionMarkers*, 51 *domainBoostTerms*).
3. **Ontologi & Pola SPO (`domain/ontology/OntologyLoader.kt`):**
   - Memuat `app/src/main/assets/document_ontology.json` (9 kelas konsep, 32 relasi) dan `app/src/main/assets/spo_pattern_dictionary.json` (17 pola regex SPO dengan `negationGuards`).
4. **Mesin Inferensi (`domain/inference/RuleInferenceEngine.kt`):**
   - Memuat `app/src/main/assets/production_rules.json` (16 aturan `IF-THEN` berprioritas).
   - Menjalankan `executeForwardChaining()` dengan *priority ordering* dan *refraction* (`firedRules`), menghasilkan `InferenceResult` & `InferenceTrace`.
5. **Peringkas & Orkestrator:**
   - `domain/summary/FactBasedSummarizer.kt`
   - `data/repository/DocumentAnalysisRepository.kt`
6. **Database & Penyimpanan Dasar:**
   - `data/database/AppDatabase.kt` (Room v2), `AnalysisHistoryDao.kt`, `AnalysisHistoryEntity.kt`, `HistoryDao.kt`.
   - Penyimpanan file dasar ke `Documents/VelaPDF` (`Environment.DIRECTORY_DOCUMENTS`) sudah ada di `ImageToPdfViewModel.kt`, `MergePdfViewModel.kt`, `EditImageViewModel.kt`, `PdfToImageViewModel.kt`, `SettingsScreen.kt`, dan `res/xml/filepaths.xml`.

### B. Fitur yang Belum Ada (Target Pekerjaan Anda)

1. **Pengarsipan Otomatis ke Sub-Folder Kategori (`AutoArchiveManager`):** Belum ada pemetaan otomatis hasil inferensi kategori ke sub-folder `Documents/VelaPDF/<Kategori>/`.
2. **Pencarian Berbasis Isi (`ContentSearchManager` / Room FTS4):** `AnalysisHistoryDao.kt` saat ini hanya melakukan query `SELECT * FROM analysis_history_table ORDER BY timestamp DESC` (belum ada pencarian isi teks hasil OCR & saran dokumen relevan).
3. **Sinkronisasi Aturan Kategori dengan 6 Folder Arsip:** Memastikan `document_ontology.json` dan `production_rules.json` secara eksplisit memetakan dokumen ke 5 kategori prioritas + 1 kategori *fallback*.

---

## 3. Spesifikasi Tugas yang Harus Dikerjakan

### Tugas 1: Penyelarasan Kategori Arsip di Basis Pengetahuan JSON

Pastikan aturan klasifikasi (`KLASIFIKASI_DOKUMEN`) di `app/src/main/assets/document_ontology.json` dan `app/src/main/assets/production_rules.json` mendukung pemetaan deterministik ke **6 folder kategori berikut**:

1. `Administrasi_Sekolah` (surat dinas, SK, edaran, undangan rapat, tata tertib)
2. `Perangkat_Pembelajaran` (RPP, modul ajar, silabus, ATP, bahan ajar, buku referensi)
3. `Evaluasi_dan_Asesmen` (soal ujian, kisi-kisi, rubrik penilaian, rekap nilai/asesmen)
4. `Identitas_dan_Sertifikat` (KTP, Kartu Keluarga, ijazah, sertifikat pelatihan/pendidik)
5. `Laporan_Kegiatan` (laporan kelas, laporan kinerja guru, laporan pertanggungjawaban)
6. `Lainnya` (*fallback* aman apabila tidak ada aturan kategori yang terpenuhi)

> **Catatan:** Atur nilai `priority` pada `production_rules.json` secara jelas agar dokumen gabungan (misalnya *"Laporan Hasil Asesmen"*) diselesaikan secara konsisten tanpa bentrokan.

### Tugas 2: Implementasi Modul Pengarsipan Otomatis (`AutoArchiveManager`)

- **Lokasi Arsitektur:**
  - Interface/kontrak & pemeta kategori folder di layer `domain/` (misalnya `domain/archive/ArchiveCategoryMapper.kt`).
  - Implementasi operasi berkas Android di layer `data/` (misalnya `data/archive/AutoArchiveManager.kt`), diinjeksi via Dagger Hilt.
- **Aturan Scoped Storage (Android 10+ / API 29+):**
  - Gunakan **`MediaStore.Files` API** dengan `MediaColumns.RELATIVE_PATH = "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF/$categoryFolder/"` untuk API 29+, dan `File` di `Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)/VelaPDF/$categoryFolder/` untuk API 26–28.
  - **DILARANG** menambahkan izin `MANAGE_EXTERNAL_STORAGE`.
  - Tangani duplikasi nama berkas secara aman (misalnya menambah sufiks timestamp/indeks jika file dengan nama sama sudah ada).
  - Catat URI/path tujuan hasil pengarsipan (`archivedUri`, `archiveCategory`) ke `AnalysisHistoryEntity` (naikkan versi Room atau tambahkan migrasi database dengan aman).

### Tugas 3: Implementasi Pencarian Berbasis Isi (`ContentSearchManager` & Room FTS4)

- **Basis Data Lokal:**
  - Simpan teks bersih hasil ekstraksi OCR/iText7, judul/nama file asli, kategori arsip, kata kunci utama (`topKeywords`), tanggal pemindaian, dan `archivedUri` di Room.
  - Aktifkan pencarian cepat menggunakan **Room `@Fts4`** (atau kueri SQL terindeks pada teks isi + metadata) di `data/database/` agar pengguna cukup mengetikkan kata kunci isi (contoh: `"Laporan kelas"`) untuk langsung menemukan dokumen meskipun nama filenya acak (contoh: `Scan_20261118_001.pdf`).
- **Penanganan *Broken URI*:**
  - Saat pengguna memilih hasil pencarian untuk dibuka/pratinjau, validasi ketersediaan berkas melalui `ContentResolver.openFileDescriptor` / `DocumentFile`. Jika berkas fisik sudah dihapus manual oleh pengguna melalui File Manager eksternal, tampilkan pesan yang informatif di UI dan tawarkan pembersihan entri indeks tersebut.

### Tugas 4: Integrasi ke Pipeline & UI

- Hubungkan `AutoArchiveManager` pada akhir alur `DocumentAnalysisRepository.kt` (setelah `RuleInferenceEngine` menentukan kategori dokumen, atau sediakan opsi konfirmasi/otomatis di UI `DocumentSummaryScreen.kt` / `ImageToPdfScreen.kt`).
- Hubungkan fitur pencarian berbasis isi ke layar pencarian/riwayat (`HistoryScreen.kt` atau `AskVelaScreen.kt` / layar pencarian khusus) dengan tampilan badge kategori folder arsip serta potongan teks/alasan kecocokan.

---

## 4. Batasan & Prinsip Wajib untuk AI Agent

1. **100% Offline Core:** Seluruh alur ekstraksi, NLP, ontologi, *Forward Chaining*, pengarsipan folder, dan pencarian isi **wajib berjalan luring tanpa jaringan**. Jangan menyentuh `AuthViewModel.kt` atau mengirim teks/metadata dokumen ke Firebase/cloud mana pun.
2. **Clean Architecture & SRP:** Jangan menaruh logika file I/O, SQL, atau *regex* di dalam `ViewModel`. `ViewModel` hanya berkomunikasi dengan `Repository` dan memancarkan `StateFlow`.
3. **Pertahankan Fitur Eksisting:** Pastikan fitur yang sudah ada (`ImageToPdf`, `MergePdf`, `PdfToImage`, `EditImage`, `DocumentSummary`, `AskVela`) tetap berjalan normal dan tidak mengalami regresi.
4. **Migrasi Database Aman:** Jika mengubah skema `AnalysisHistoryEntity.kt`, naikkan `version` pada `AppDatabase.kt` dan sediakan `Migration` yang aman (atau pastikan skema FTS sinkron).
5. **Verifikasi Wajib Setelah Implementasi:**
   - Tambahkan *unit test* untuk pemetaan 6 kategori folder arsip, pencegahan konflik prioritas aturan di `RuleInferenceEngine`, dan kueri pencarian isi.
   - Jalankan `./gradlew testDebugUnitTest` dan `./gradlew assembleDebug` (atau perintah Gradle proyek) dan pastikan seluruhnya lulus tanpa error.
