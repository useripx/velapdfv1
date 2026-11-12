# Arsip Implementation Plan — Tahap 04: Finalisasi Data Bab IV (Black-Box, SUS & Opsional Benchmark ARM64 USB), Audit Sisa UI/Legacy, & Persiapan Rilis Penutup (`v1.6.0`)

> **STATUS:** **SELESAI DIIMPLEMENTASIKAN (Diarsipkan ke Tahap 04 — Siap UAT & Rilis `v1.6.0`)**  
> **BRANCH KERJA:** `feature/04_finalisasi_bab4_dan_audit_akhir`  
> **VERSI BASIS:** `v1.5.0` → Menuju Rilis Penutup `v1.6.0` (menunggu konfirmasi `buatkan rilis` dari `@useripx`)  
> **TANGGAL PENYELESAIAN:** 12/11/2026

---

## Ringkasan Realisasi Paket Kerja Tahap 04

1. **Paket 4A (Finalisasi Bab IV Skripsi, Black-Box, SUS & Sidang Akhir):**
   - Tersusun [`laporan_bab4_hasil_pengujian.md`](../../alatuji/06_pemetaan_tugas_akademik/laporan_bab4_hasil_pengujian.md) berisi perbandingan empiris 17 dokumen (64 halaman) antara Tahap 02 (`341.452 ms` / `20.085,41 ms` per doc) dan Tahap 03 (`25.333 ms` / `1.490,18 ms` per doc — percepatan `13,48×` / reduksi `-92,58%`, penghematan `Native Heap` `-70,97%`), pengujian fungsional *Black-Box Testing* Formula `(2.1)` ($P_{valid} = 9/9 = 100{,}0\%$), serta templat **Kuesioner SUS 10 Butir siap sebar** (`Formula (2.2)–(2.5)`) yang dipisahkan jujur dari simulasi *Toy Walkthrough* ($\overline{\text{SUS}} = 78{,}50$).
   - Tersusun [`aturan/simpan/tahap4.md`](../../simpan/tahap4.md) (`Q37`–`Q42`) dan pembaruan [`Panduan_Belajar_Dosen.md`](../Panduan_Belajar_Dosen.md).
2. **Paket 4B (UAT Manual Infinix Note 30):**
   - Koneksi kabel USB ADB ke Infinix Note 30 tidak aktif (`adb devices` hanya emulator), sehingga benchmark otomatis ARM64 fisik dicatat transparan sebagai opsional/belum dijalankan dan **5 poin opsional pada `Checklist_Uji_HP_Infinix_Note30.md`** (`L51, L52, L53, L62, L71`) dipertahankan `[ ]` untuk konfirmasi UAT manual terakhir oleh `@useripx`.
3. **Paket 4C (Audit UI & Sinkronisasi Tombol `History`):**
   - Menghubungkan aksi tombol `History` di `TopAppBar` pada `ImageToPdfScreen.kt`, `MergePdfScreen.kt`, dan `PdfToImageScreen.kt` menuju `Screen.History.route` via `NavGraph.kt`.
   - Menambahkan `.imePadding()` pada `bottomBar` di `ImageToPdfScreen.kt` dan `MergePdfScreen.kt`.
   - Celah legacy non-kritis (`DEF-LEG-001`, `DEF-LEG-008`) tetap diisolasi secara sadar (`Defect_Log.md`).
   - Memverifikasi `./gradlew testDebugUnitTest lintDebug assembleDebug` (`26/26` unit test PASS, `0` lint errors/warnings) serta uji UI *Dark Mode + skala font `1.25x`* di emulator (`aturan/Docs/Evidence/SS/valid/tahap4/`).
4. **Paket 4D (Panduan Unggah APK GitHub Release — Opsi 1):**
   - Menyertakan panduan instalasi dan perintah `gh release upload` / `gh release create` serta unggah Web UI di `laporan_bab4_hasil_pengujian.md` Bagian `4.5`.
