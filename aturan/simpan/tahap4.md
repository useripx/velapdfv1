# CATATAN SIDANG & PEMETAAN TAHAP 04: FINALISASI BAB IV & AUDIT AKHIR

> **Tahap:** Tahap 04 (Finalisasi Bab IV Skripsi, Black-Box, SUS & Audit Akhir)  
> **Branch Kerja:** `feature/04_finalisasi_bab4_dan_audit_akhir`  
> **Target Rilis Berikutnya:** `v1.6.0` (menunggu konfirmasi UAT final & perintah `buatkan rilis` dari Yogi)  
> **Dokumen Sumber:** [`laporan_bab4_hasil_pengujian.md`](../alatuji/06_pemetaan_tugas_akademik/laporan_bab4_hasil_pengujian.md), [`pemetaan_ke_tugas_4.md`](../alatuji/06_pemetaan_tugas_akademik/pemetaan_ke_tugas_4.md)

---

## 1. Ringkasan Capaian Tahap 04 untuk Presentasi Sidang

1. **Sinkronisasi Navigasi & Polish UI (`Paket 4C`):**
   - Menghubungkan aksi tombol **Riwayat (`History`)** pada `TopAppBar` di 3 layar utilitas utama (`ImageToPdfScreen`, `MergePdfScreen`, `PdfToImageScreen`) via `NavGraph.kt` agar konsisten membuka `HistoryScreen` (tidak lagi placeholder `/* TODO History */`).
   - Menambahkan `.imePadding()` pada `bottomBar` di `ImageToPdfScreen` dan `MergePdfScreen` sehingga kolom input nama berkas tetap terlihat saat *soft keyboard* muncul, serta memverifikasi rendering di **Dark Mode** + **skala font `1.25x`** pada emulator `Tes_untuk_Real_Phone`.
   - Celah arsitektural lama non-kritis (`DEF-LEG-001` pada `HomeScreen.kt` dan `DEF-LEG-008` pada `OcrPreviewScreen.kt`) tetap diisolasi secara sadar agar stabilitas fitur teruji tetap terjaga (`clean architectural boundary`).
2. **Finalisasi Data Bab IV (`Paket 4A`):**
   - Agregasi resmi 17 dokumen (64 halaman): rata-rata total waktu pemrosesan turun **`92,58%`** dari `20.085,41 ms` (`20,09 dtk`, murni OCR Tahap 02) menjadi **`1.490,18 ms`** (`1,49 dtk`, Hybrid iText7 + ML Kit Selective OCR Tahap 03) — **percepatan `13,48×`** (dan percepatan ekstraksi **`15,87×`** dari `19.951,47 ms` → `1.257,47 ms`).
   - Surat resmi 1 halaman (`SK-01` s.d. `SK-05`) diproses dalam **`49–57 ms`**, sementara dokumen panjang pindaian (`Roadmap.pdf`, 19 halaman) otomatis memakai jalur `HYBRID` dalam `11.187 ms` (vs `44.557 ms`).
   - Efisiensi memori: rata-rata `Total PSS` turun **`24,16%`** (`328,47 MB` → `249,12 MB`) dan `Native Heap` turun **`70,97%`** (`129,04 MB` → `37,46 MB`).
   - Validasi Fungsional *Black-Box Testing* Formula `(2.1)` mencapai **$P_{valid} = (9/9) \times 100\% = 100{,}0\%$**, diperkuat **26/26 unit test PASS** (`testDebugUnitTest`) dan **0 Lint error / 0 Lint warning**.
   - Instrumen **kuesioner SUS 10 butir siap sebar** (`Formula (2.2)–(2.5)`) disiapkan terpisah secara jujur dari data simulasi *Toy Walkthrough* ($\overline{\text{SUS}} = 78{,}50$).
3. **Kesiapan Distribusi APK (`Paket 4D — Opsi 1`):**
   - Menyusun panduan perintah **`gh` CLI** (`gh release upload` / `gh release create`) dan GitHub Web UI agar aset `.apk` di folder lokal `release/` dapat dilampirkan ke GitHub Release tanpa memasukkan file biner `.apk` ke dalam riwayat Git.

---

## 2. Daftar Tanya Jawab Simulasi Sidang (Q37 – Q42)

### Q37 — Mengapa pada dokumen KHS (`KHS1.pdf`–`KHS5.pdf`) nilai `compression_pct` tercatat `0,0%`, sedangkan pada jurnal mencapai `89,5%–92,5%`? Apakah peringkasannya gagal?
**Jawaban Inti:** Tidak gagal, melainkan desain proteksi *no-blind-truncation*. Dokumen `KHS1`–`KHS5` hanya terdiri atas 1 halaman pendek berisi tabel mata kuliah dan nilai IPK (`facts_count = 2`). Jika dipaksa dipotong 70%, baris nilai mata kuliah akan hilang. Sebaliknya, artikel jurnal 8–10 halaman (`12`, `13`, `14`) dan `Roadmap.pdf` (19 halaman) memiliki narasi panjang sehingga `FactBasedSummarizer` memadatkannya hingga `87,0%–92,5%` tanpa membuang fakta kunci ontologi.

### Q38 — Mengapa waktu `NLP + Inference` di Tahap 03 sedikit lebih besar rata-ratanya (`232,71 ms` vs `133,94 ms` di Tahap 02)?
**Jawaban Inti:** Peningkatan minor sekitar `98,77 ms` tersebut berasal dari dua tahap pengayaan mutu di Tahap 03: (1) normalisasi & pembersihan artefak teks PDF mentah oleh `TextExtractionCleaner`, dan (2) evaluasi 16 aturan produksi beserta *scoring* kelengkapan poin kunci (`RuleKeyPoint` + `ontology_bindings`). Pengorbanan `< 0,1 detik` ini jauh terbayar karena total waktu ekstraksi justru turun **18,7 detik per dokumen** (`20,09 dtk` → `1,49 dtk`).

### Q39 — Apakah angka $\overline{\text{SUS}} = 78{,}50$ di `pemetaan_ke_tugas_4.md` sudah merupakan hasil survei mahasiswa sungguhan?
**Jawaban Inti *(kejujuran akademik kritis)*:** Bukan. Angka `78,50` pada `pemetaan_ke_tugas_4.md` adalah **simulasi langkah perhitungan (*worked example / toy walkthrough*)** untuk menunjukkan cara menghitung Formula `(2.2)–(2.5)`. Untuk data lapangan sesungguhnya di Bab IV, kami telah menyiapkan lembar kuesioner SUS 10 butir siap sebar pada `laporan_bab4_hasil_pengujian.md` Bagian `4.4` yang dapat langsung dibagikan ke responden setelah mencoba APK rilis.

### Q40 — Bagaimana Anda memastikan keamanan saat memproses berkas PDF atau konfigurasi XML di Android secara luring?
**Jawaban Inti:** Seluruh komponen AI dan utilitas PDF beroperasi 100% lokal di perangkat (*Airplane Mode ON* = 0 byte trafik jaringan), memanfaatkan `iText7` + `Google ML Kit` on-device dan `Room SQLite`. Untuk parsing XML/SVG/konfigurasi di lingkungan Android yang tidak mendukung fitur `disallow-doctype-decl` standar JDK, digunakan `AndroidSafeXmlParserFactory` (`ADR-006`) untuk mencegah celah XXE tanpa memicu `ParserConfigurationException`.

### Q41 — Mengapa benchmark 17 dokumen pada CSV direkam di emulator, sementara uji UAT kamera dilakukan di Infinix Note 30? Apakah itu sah secara metodologis?
**Jawaban Inti:** Sah asalkan dijelaskan secara transparan (*testbed invariance disclosure*). Emulator `Tes_untuk_Real_Phone` menjaga kondisi CPU/RAM dan skenario 17 PDF tetap identik antar Tahap 02 dan Tahap 03 sehingga perbandingan *before-after* (`13,48×` speedup, `-70,97%` Native Heap) bersifat adil (*apple-to-apple*). Sementara itu, kemampuan sensor kamera nyata (`ML Kit Document Scanner`), izin runtime Android 13+, rentang halaman interaktif (`Hal. 1 - 5` pada `Roadmap.pdf`), dan kondisi *Airplane Mode* diverifikasi langsung pada perangkat fisik **Infinix Note 30 (`X6833B`)**.

### Q42 — Mengapa tidak memasukkan berkas `.apk` langsung ke branch `main` di GitHub?
**Jawaban Inti:** Sesuai praktik terbaik rekayasa perangkat lunak (`gitignore` untuk `*.apk` dan `release/`), memasukkan file biner `68–77 MB` ke dalam histori commit Git akan membengkakkan ukuran repositori secara permanen di setiap rilis. Jalur distribusi resmi adalah melampirkan file `.apk` sebagai **GitHub Release Assets** (baik via Web UI maupun perintah `gh release upload` / `gh release create`) agar source code di branch `main` tetap bersih, ringan, dan terverifikasi checksum SHA-256.
