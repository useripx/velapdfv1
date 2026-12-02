# LAPORAN HASIL PENGUJIAN BAB IV: IMPLEMENTASI RULE-BASED INFERENCE PADA SISTEM VELAPDF

> **Mata Kuliah / Skripsi:** Metodologi Penelitian — Tugas Akhir S-1 Teknik Informatika  
> **Mahasiswa:** Yogi Ario Pratama (`NPM: 2313020004`, Kelas `4B`)  
> **Program Studi:** S-1 Teknik Informatika, Universitas Nusantara PGRI Kediri  
> **Dosen Pembimbing:** Rony Heri Irawan, M.Kom.  
> **Versi Basis Pengujian:** `v1.5.0` → Pre-Release `v1.6.0` (Tahap 04 — Audit Akhir & Finalisasi Bab IV)  
> **Status Dokumen:** Siap dijadikan draf inti **Bab IV (Hasil dan Pembahasan)**, disertai kuesioner **SUS siap sebar** dan panduan unggah aset APK GitHub Release (`gh` CLI / Web UI).

---

## 4.1 Lingkungan Pengujian Aktual (*Testbed* & Transparansi Akademik)

Pengukuran eksperimental dan pengujian fungsional sistem VelaPDF dilakukan pada konfigurasi berikut:

1. **Perangkat Uji Terkontrol (Emulator Eksperimen Benchmark 17 Dokumen):**
   - Android Emulator AVD `Tes_untuk_Real_Phone` (Android 13 / API 33, arsitektur `x86_64`), digunakan untuk pengambilan data benchmark terkunci pada **Tahap 02** (`benchmark_results_tahap2.csv`) dan **Tahap 03** (`benchmark_results_tahap3.csv`) serta uji aksesibilitas **skala font `1.25x`** dan **Dark Mode**.
2. **Perangkat Target Fisik Lapangan (UAT Kamera & *Airplane Mode*):**
   - **Infinix Note 30 (`X6833B`)** untuk pengujian langsung kamera dokumen fisik (*ML Kit Document Scanner*), pemilihan gambar galeri, rentang halaman PDF multi-halaman (`Hal. 1 - 5` pada `Roadmap.pdf`), serta validasi 100% luring dalam kondisi *Airplane Mode ON*.
   - *Catatan Transparansi Testbed:* Dokumen usulan awal ([`testbed_hardware_software.md`](../05_spesifikasi_testbed/testbed_hardware_software.md)) mencantumkan Xiaomi Redmi Note 11 sebagai profil acuan awal proposal. Dalam implementasi dan UAT lapangan Tahap 03–04, perangkat fisik aktual yang digunakan peneliti adalah **Infinix Note 30 (`X6833B`)**, sedangkan data benchmark 17 dokumen pada CSV direkam pada lingkungan emulator terkunci. Data benchmark *real-device* ARM64 via USB ADB di Infinix Note 30 bersifat opsional dan belum dijalankan karena keterbatasan koneksi ADB fisik saat Tahap 04.
3. **Host Build & Integritas Kode:**
   - Gradle Build System (Kotlin `2.0.21`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`), Google ML Kit Text Recognition (`16.0.1`), Google ML Kit Document Scanner (`16.0.0-beta1`), iText7 Core (`7.2.5`), Android Room (`2.6.1`), Dagger Hilt (`2.51.1`), dan **26/26 automated unit test** (`testDebugUnitTest`, 0 fail, 0 skip).

---

## 4.2 Evaluasi Kinerja Pipeline Hybrid (Tahap 02 vs Tahap 03)

Untuk menjawab permasalahan latensi OCR murni pada dokumen digital vektor, Tahap 03 menerapkan strategi **Hybrid PDF Extraction (`ADR-006`)**: sistem terlebih dahulu mengekstrak teks native via `iText7` (`PdfTextExtractor`) beserta pembersihan karakter *noise* (`TextExtractionCleaner`), dan hanya memanggil `ML Kit OCR` secara selektif pada halaman hasil pindaian/bitmap (*mode* `HYBRID`).

### 4.2.1 Rekapitulasi Agregat 17 Dokumen Uji (Total 64 Halaman)

Data berasal langsung dari [`benchmark_results_tahap2.csv`](../05_spesifikasi_testbed/benchmark_results_tahap2.csv) dan [`benchmark_results_tahap3.csv`](../05_spesifikasi_testbed/benchmark_results_tahap3.csv):

| Metrik Evaluasi (17 Dokumen, 64 Halaman) | Tahap 02 (Pure ML Kit OCR) | Tahap 03 (Hybrid iText7 + Selective OCR) | Perubahan / Peningkatan |
| :--- | :---: | :---: | :--- |
| **Total Waktu Ekstraksi + Inferensi** | `341.452 ms` (`341,45 detik`) | `25.333 ms` (`25,33 detik`) | **Turun `92,58%`** |
| **Rata-rata Waktu Ekstraksi/OCR per Dokumen** | `19.951,47 ms` | `1.257,47 ms` | **Percepatan `15,87×`** |
| **Rata-rata Waktu NLP + Rule Inference** | `133,94 ms` | `232,71 ms` | Overhead minor `+98,77 ms` untuk *cleaning* & perluasan aturan |
| **Rata-rata Total Waktu Proses per Dokumen** | `20.085,41 ms` (`20,09 detik`) | `1.490,18 ms` (`1,49 detik`) | **Percepatan `13,48×`** |
| **Rentang Waktu Total (Min – Max)** | `2.246 ms` – `76.396 ms` | `49 ms` – `11.187 ms` | Dokumen surat resmi kini `< 60 ms` |
| **Rata-rata Konsumsi Total Memori (`Total PSS`)** | `328,47 MB` | `249,12 MB` | **Hemat `79,35 MB` (`-24,16%`)** |
| **Rata-rata Native Heap Setelah Proses** | `129,04 MB` | `37,46 MB` | **Hemat `91,58 MB` (`-70,97%`)** |
| **Rata-rata Java Heap Delta** | `1,65 MB` | `1,28 MB` | **Hemat `0,37 MB` (`-22,42%`)** |

### 4.2.2 Perbandingan Lengkap per Dokumen Uji

| Dokumen Uji | Hal. | Waktu Total Tahap 02 (ms) | Waktu Total Tahap 03 (ms) | Mode Ekstraksi (Tahap 03) | Kategori Terdeteksi (`Rule Engine`) | Rules Terpicu | Kompresi (%) |
| :--- | :---: | :---: | :---: | :---: | :--- | :--- | :---: |
| `12 Penerapan Model Ontologi...pdf` | 10 | `62.289` | `4.937` | `NATIVE_ITEXT7` | Artikel / Jurnal Ilmiah | `RULE_14,10,11,16` (4) | `89,5%` |
| `13 Konsep Ontologi pada Manajemen...pdf` | 9 | `76.396` | `3.796` | `NATIVE_ITEXT7` | Artikel / Jurnal Ilmiah | `RULE_14,10,16` (3) | `92,5%` |
| `14 Pengklasifikasian Dokumen Teks...pdf` | 8 | `64.608` | `2.817` | `NATIVE_ITEXT7` | Artikel / Jurnal Ilmiah | `RULE_14,10,11,16` (4) | `91,5%` |
| `KHS1.pdf` | 1 | `5.341` | `207` | `NATIVE_ITEXT7` | Buku Ajar / Referensi Teknis | `RULE_09` (1) | `0,0%` |
| `KHS2.pdf` | 1 | `5.842` | `65` | `NATIVE_ITEXT7` | Dokumen Informatif / Materi Bacaan | `RULE_13` (1) | `0,0%` |
| `KHS3.pdf` | 1 | `5.813` | `70` | `NATIVE_ITEXT7` | Dokumen Informatif / Materi Bacaan | `RULE_13` (1) | `0,0%` |
| `KHS4.pdf` | 1 | `5.789` | `76` | `NATIVE_ITEXT7` | Dokumen Informatif / Materi Bacaan | `RULE_13` (1) | `0,0%` |
| `KHS5.pdf` | 1 | `5.868` | `90` | `NATIVE_ITEXT7` | Dokumen Informatif / Materi Bacaan | `RULE_13` (1) | `0,0%` |
| `Roadmap.pdf` | 19 | `44.557` | `11.187` | `HYBRID` | Buku Ajar / Referensi Teknis | `RULE_09,10,12` (3) | `87,0%` |
| `SK-01_Surat_Keputusan_Rektor.pdf` | 1 | `2.951` | `57` | `NATIVE_ITEXT7` | Surat Keputusan (SK) | `RULE_01,07` (2) | `49,4%` |
| `SK-02_Surat_Edaran_Jadwal_KRS.pdf` | 1 | `2.445` | `56` | `NATIVE_ITEXT7` | Surat Edaran (SE) | `RULE_02,05,07` (3) | `58,0%` |
| `SK-03_Pedoman_SOP_Ujian_Skripsi.pdf` | 1 | `2.818` | `55` | `NATIVE_ITEXT7` | Pedoman SOP | `RULE_03,05,07` (3) | `48,4%` |
| `SK-04_Peraturan_Tata_Tertib_Kampus.pdf` | 1 | `2.246` | `57` | `NATIVE_ITEXT7` | Peraturan & Regulasi | `RULE_04,06,07` (3) | `48,5%` |
| `SK-05_Laporan_Ringkasan_Kegiatan.pdf` | 1 | `3.397` | `49` | `NATIVE_ITEXT7` | Laporan Resmi / Pertanggungjawaban | `RULE_08,07` (2) | `38,0%` |
| `Transkip1.pdf` | 2 | `23.047` | `1.027` | `NATIVE_ITEXT7` | Buku Ajar / Referensi Teknis | `RULE_09` (1) | `78,4%` |
| `Transkip2.pdf` | 2 | `16.872` | `311` | `NATIVE_ITEXT7` | Dokumen Informatif / Umum | `-` (0) | `65,8%` |
| `next.pdf` | 4 | `11.173` | `476` | `NATIVE_ITEXT7` | Buku Ajar / Referensi Teknis | `RULE_09,10` (2) | `65,5%` |

### 4.2.3 Pembahasan Temuan Eksperimental
1. **Dominasi Jalur Native & Keamanan Hybrid Fallback:** `16` dari `17` dokumen berhasil diproses melalui jalur cepat `NATIVE_ITEXT7` karena mengandung lapisan teks digital, sementara `Roadmap.pdf` (19 halaman campuran gambar/pindaian) otomatis memicu jalur `HYBRID` dan tetap **3,98× lebih cepat** (`11.187 ms` vs `44.557 ms`).
2. **Efisiensi Memori Native Heap:** Penghindaran rendering bitmap resolusi tinggi untuk dokumen teks digital menurunkan `Native Heap` rata-rata sebesar **70,97%** (`129,04 MB` → `37,46 MB`), mengurangi risiko `OutOfMemoryError` pada gawai Android kelas menengah.
3. **Karakteristik Rasio Kompresi Dokumen Panjang vs Pendek:** Pada jurnal ilmiah (8–10 halaman) dan buku referensi (`Roadmap.pdf`, 19 halaman), rasio kompresi ringkasan mencapai **`87,0% – 92,5%`**. Pada surat resmi 1 halaman (`SK-01` s.d. `SK-05`), rasio kompresi berkisar **`38,0% – 58,0%`** agar poin faktual kritis (`RuleKeyPoint`, tenggat, nomor surat, larangan) tidak hilang. Pada dokumen tabular pendek (`KHS1` s.d. `KHS5`), nilai kompresi `0,0%` terjadi karena seluruh baris teks inti tetap dipertahankan utuh agar angka akademik tidak terbuang (*no-blind-truncation*).

---

## 4.3 Hasil Pengujian Fungsional (*Black-Box Testing* — Formula `(2.1)`)

Berdasarkan Formula `(2.1)` ([`pemetaan_ke_tugas_4.md`](pemetaan_ke_tugas_4.md)):

$$\tag{2.1} P_{valid} = \left( \frac{m}{n} \right) \times 100\%$$

| Kode Uji | Modul / Fitur | Skenario & Masukan Uji (*Test Input*) | Luaran Harapan (*Expected Output*) | Luaran Aktual (*Actual Output*) | Status |
| :---: | :--- | :--- | :--- | :--- | :---: |
| **TC-01** | Klasifikasi & Inferensi Surat Keputusan | `SK-01_Surat_Keputusan_Rektor.pdf` (`112/SK/UNP-KD/X/2026`) — *Airplane Mode ON* | Terdeteksi kategori `Surat Keputusan (SK)`, terpicu `RULE_01` & `RULE_07`, nomor & tenggat terekstraksi. | Kategori `Surat Keputusan (SK)` tepat, `RULE_01|RULE_07` dieksekusi (`57 ms`), `17` fakta terekstraksi. | **VALID** |
| **TC-02** | Deteksi Tenggat Kritis Surat Edaran | `SK-02_Surat_Edaran_Jadwal_KRS.pdf` (`048/SE/UNP-KD/I/2026`) | Kategori `Surat Edaran (SE)`, terpicu `RULE_02|RULE_05|RULE_07`, tenggat `25 Januari 2026` terangkat. | Peringatan tenggat & 5 rule key-points tampil jelas (`56 ms`). | **VALID** |
| **TC-03** | Ekstraksi Alur Prosedur SOP | `SK-03_Pedoman_SOP_Ujian_Skripsi.pdf` (`SOP/FT-TI/2026/03`) | Kategori `Pedoman SOP`, terpicu `RULE_03|RULE_05|RULE_07`, syarat & alur tersaji. | Kategori tepat, `RULE_03|RULE_05|RULE_07` dieksekusi (`55 ms`). | **VALID** |
| **TC-04** | Deteksi Klausul Larangan & Sanksi | `SK-04_Peraturan_Tata_Tertib_Kampus.pdf` (`05 TAHUN 2026`) | Kategori `Peraturan & Regulasi`, terpicu `RULE_04|RULE_06|RULE_07`, larangan terisolasi. | Kategori tepat, `RULE_04|RULE_06|RULE_07` dieksekusi (`57 ms`). | **VALID** |
| **TC-05** | Ringkasan Laporan Pertanggungjawaban | `SK-05_Laporan_Ringkasan_Kegiatan.pdf` | Kategori `Laporan Resmi / Pertanggungjawaban`, terpicu `RULE_08|RULE_07`. | Kategori tepat, `RULE_08|RULE_07` dieksekusi (`49 ms`), angka capaian terjaga. | **VALID** |
| **TC-06** | Penanganan Masukan Ilegal / Korup | Berkas kosong / PDF tidak valid (`0 byte`) + unit test batas ekstraksi | Menolak berkas korup dengan pesan galat aman tanpa crash / ANR (`AndroidSafeXmlParserFactory`). | Error tertangani rapi (`Result.failure` / notifikasi error) tanpa *force close*. | **VALID** |
| **TC-07** | Rentang Halaman Selektif Multi-Halaman | `Roadmap.pdf` (19 halaman), pilih rentang `Hal. 1 - 5` di **Infinix Note 30** | Hanya halaman 1–5 diproses, label `Cakupan: Hal. 1 - 5` tampil pada ringkasan. | Terproses lancar tanpa hang, label `Cakupan: Hal. 1 - 5` tampil sesuai. | **VALID** |
| **TC-08** | Utilitas PDF & Navigasi Riwayat (`Tahap 04`) | `Image to PDF`, `Merge PDF`, `PDF to Image` (`DEF-FIX-001`), ikon `History` di `TopAppBar`, tombol Kembali ke Beranda (`DEF-FIX-002`) | Tidak ada kontrol tumpang tindih di `PDF to Image`; ikon `History` membuka `HistoryScreen`; tombol kembali kembali ke Beranda. | Tata letak bersih, pencarian & hapus massal riwayat berjalan, navigasi antar layar mulus. | **VALID** |
| **TC-09** | Aksesibilitas & Privasi Luring | `Airplane Mode ON` + Skala Font `1.25x` + *Dark Mode* + `Permission` Android 13 | Seluruh analisis berjalan tanpa internet, tidak ada teks terpotong/tumpang tindih. | Lulus verifikasi pada perangkat fisik (`Infinix Note 30`) dan emulator `Tes_untuk_Real_Phone`. | **VALID** |

**Kalkulasi Formula `(2.1)`:**
- Jumlah skenario valid ($m$) = `9`
- Total skenario teruji ($n$) = `9`
$$P_{valid} = \left( \frac{9}{9} \right) \times 100\% = 100{,}0\%$$

*(Catatan: Selain 9 skenario Black-Box di atas, validasi White-Box/Unit Testing melalui `./gradlew testDebugUnitTest` mencatat **26 dari 26 kasus uji (`100%`) berstatus PASS** setelah suntingan kode terakhir pada Tahap 04.)*

---

## 4.4 Instrumen Siap Sebar Evaluasi Usability (*System Usability Scale* / SUS)

> [!IMPORTANT]
> **Pemisahan Data Simulasi vs Data Lapangan:** Nilai $\overline{\text{SUS}} = 78{,}50$ pada [`pemetaan_ke_tugas_4.md`](pemetaan_ke_tugas_4.md) merupakan *Worked Example / Toy Walkthrough* simulasi metodologis, **bukan** klaim hasil responden nyata. Bagian di bawah ini adalah **instrumen siap sebar** untuk pengambilan data aktual pada rekan mahasiswa / pengguna uji setelah mencobakan APK `VelaPDF`.

### 4.4.1 Kuesioner SUS 10 Butir (Skala Likert 1 = Sangat Tidak Setuju s.d. 5 = Sangat Setuju)

| No. | Pernyataan Instrumen SUS (Adaptasi Bahasa Indonesia — Brooke, 1996) | Polaritas | Skor (1–5) |
| :---: | :--- | :---: | :---: |
| **P1** | Saya berpikir akan sering menggunakan sistem VelaPDF ini untuk membaca/merangkum dokumen. | Positif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P2** | Saya merasa sistem VelaPDF ini terlalu rumit untuk digunakan. | Negatif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P3** | Saya merasa sistem VelaPDF ini sangat mudah untuk digunakan. | Positif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P4** | Saya membutuhkan bantuan orang lain atau teknisi untuk menggunakan sistem ini. | Negatif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P5** | Saya merasa fitur-fitur (OCR, ASK Vela, utilitas PDF, Riwayat) terintegrasi dengan baik. | Positif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P6** | Saya merasa terlalu banyak hal yang tidak konsisten pada antarmuka sistem ini. | Negatif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P7** | Saya rasa kebanyakan orang akan cepat mempelajari cara menggunakan sistem VelaPDF ini. | Positif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P8** | Saya merasa sistem ini membingungkan saat pertama kali dioperasikan. | Negatif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P9** | Saya merasa percaya diri saat mengoperasikan sistem VelaPDF secara luring (*offline*). | Positif | ☐1 ☐2 ☐3 ☐4 ☐5 |
| **P10** | Saya perlu mempelajari banyak hal teknis terlebih dahulu sebelum dapat memakai sistem ini. | Negatif | ☐1 ☐2 ☐3 ☐4 ☐5 |

### 4.4.2 Rumus Perhitungan & Templat Rekap Skor Aktual Responden

Mengacu pada Formula `(2.2)` – `(2.5)`:
- Butir Ganjil (`P1, P3, P5, P7, P9`): $S_{k,i} = X_{k,i} - 1$ **(2.2)**
- Butir Genap (`P2, P4, P6, P8, P10`): $S_{k,i} = 5 - X_{k,i}$ **(2.3)**
- Skor Individu: $\text{Skor}_k = \left(\sum_{i=1}^{10} S_{k,i}\right) \times 2{,}5$ **(2.4)**
- Rata-rata Kelompok ($K$ responden): $\overline{\text{SUS}} = \frac{1}{K} \sum_{k=1}^{K} \text{Skor}_k$ **(2.5)**

| Responden | P1 | P2 | P3 | P4 | P5 | P6 | P7 | P8 | P9 | P10 | $\sum S_{k,i}$ | $\text{Skor}_k$ |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **R1** | *(isi)* | | | | | | | | | | | |
| **R2** | *(isi)* | | | | | | | | | | | |
| **R3** | *(isi)* | | | | | | | | | | | |
| **R4** | *(isi)* | | | | | | | | | | | |
| **R5** | *(isi)* | | | | | | | | | | | |
| **Rata-rata ($\overline{\text{SUS}}$)** | — | — | — | — | — | — | — | — | — | — | — | **`... / K`** |

**Kriteria Keputusan Ilmiah (Bangor et al., 2008):** $\overline{\text{SUS}} \ge 68{,}00$ (*Acceptable*, *Grade C–A*), sedangkan $\overline{\text{SUS}} \ge 71{,}4$ masuk kategori *Good*, dan $> 85{,}5$ kategori *Excellent*.

---

## 4.5 Panduan Unggah APK ke GitHub Release (`Paket 4D — Opsi 1`)

Pada audit terminal Tahap 04, GitHub CLI (`gh`) belum terpasang di stasiun kerja Windows ini. Berikut panduan praktis agar APK hasil build lokal di folder `release/` (seperti `release/VelaPDF-v1.5.0-debug.apk` atau rilis mendatang `v1.6.0`) dapat diunggah resmi ke GitHub Release:

### Cara A — Menggunakan GitHub CLI (`gh`) (Disarankan untuk Rilis Berulang)
1. **Pasang `gh` CLI (sekali saja di PowerShell):**
   ```powershell
   winget install --id GitHub.cli
   ```
   *(Tutup dan buka ulang PowerShell setelah instalasi agar perintah `gh` dikenali `PATH`.)*
2. **Login akun GitHub pengelola repo `useripx/velapdfv1`:**
   ```powershell
   gh auth login
   ```
   Pilih `GitHub.com` → `HTTPS` → `Login with a web browser` lalu ikuti kode otentikasi.
3. **Unggah APK ke Release yang sudah ada (mis. `v1.4.0` atau `v1.5.0`):**
   ```powershell
   # Contoh untuk v1.5.0 (pastikan file APK ada di folder release/)
   gh release upload v1.5.0 `
     "release/VelaPDF-v1.5.0-debug.apk" `
     "release/VelaPDF-v1.5.0-release-unsigned.apk" `
     --repo useripx/velapdfv1 --clobber
   ```
4. **Buat GitHub Release baru sekaligus lampirkan APK (untuk `v1.6.0` setelah perintah `buatkan rilis`):**
   ```powershell
   gh release create v1.6.0 `
     "release/VelaPDF-v1.6.0-debug.apk" `
     "release/VelaPDF-v1.6.0-release-unsigned.apk" `
     --repo useripx/velapdfv1 `
     --title "VelaPDF v1.6.0 — Finalisasi Bab IV & Audit Akhir" `
     --notes "Rilis penutup dengan sinkronisasi tombol History di layar utilitas PDF, polish IME BottomBar, serta pembaruan dokumentasi evaluasi Bab IV."
   ```

### Cara B — Langsung via Web Browser (Tanpa Instal CLI)
1. Buka halaman repository **`https://github.com/useripx/velapdfv1/releases`**.
2. Klik tag rilis yang ingin dilengkapi (mis. **`v1.5.0`**) → klik tombol **Edit release** (ikon pensil).
3. Seret file APK dari folder lokal `C:\Users\yogia\AndroidStudioProjects\VelaPDF\release\` (mis. `VelaPDF-v1.5.0-debug.apk`) ke kotak **"Attach binaries by dropping them here or selecting them"**.
4. Klik **Update release**. *(Catatan: `.apk` tetap di-`.gitignore` agar ukuran repositori Git tetap ringan.)*
