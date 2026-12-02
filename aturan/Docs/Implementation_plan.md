# Implementation Plan — Persiapan Rilis Penutup (`v1.6.0`): UAT Final Infinix Note 30 & Rilis GitHub + Panduan Upload APK

> **STATUS:** **MENUNGGU KONFIRMASI UAT & PERINTAH `buatkan rilis`** (`v1.6.0`)  
> **TAHAPAN SAAT INI:** Tahap 04 telah selesai diimplementasikan di branch **`feature/04_finalisasi_bab4_dan_audit_akhir`**  
> **VERSI BASIS:** `v1.5.0` (`versionCode = 5`) → Target Rilis Penutup **`v1.6.0` (`versionCode = 6`)**  
> **PEMILIK PROYEK:** Yogi Ario Pratama (`@useripx`)  
> **TANGGAL:** 12/11/2026

---

## 1. Ringkasan Hasil Tahap 04 (Siap Rilis)

1. **Paket 4C (Audit UI & Navigasi Riwayat):**
   - Menghubungkan ikon `History` di `TopAppBar` pada `ImageToPdfScreen`, `MergePdfScreen`, & `PdfToImageScreen` ke `HistoryScreen` via `NavGraph.kt` (`DEF-AUD-401` selesai).
   - Menambahkan `.imePadding()` pada `bottomBar` di `ImageToPdfScreen` dan `MergePdfScreen`.
   - Mengisolasi temuan legacy non-kritis (`DEF-LEG-001`, `DEF-LEG-008`) sesuai batas perubahan aman.
   - Verifikasi build & emulator setelah suntingan terakhir: **26/26 unit test PASS**, **0 lint error / 0 lint warning**, `assembleDebug` sukses, dan 5 tangkapan layar *Dark Mode + skala font `1.25x`* tersimpan di `aturan/Docs/Evidence/SS/valid/tahap4/`.
2. **Paket 4A (Finalisasi Bab IV, Black-Box & SUS):**
   - Laporan resmi [`laporan_bab4_hasil_pengujian.md`](../alatuji/06_pemetaan_tugas_akademik/laporan_bab4_hasil_pengujian.md): rekap 17 dokumen (64 halaman) Tahap 02 (`341.452 ms` / `20.085,41 ms` per doc) vs Tahap 03 (`25.333 ms` / `1.490,18 ms` per doc — percepatan `13,48×` / reduksi latensi `92,58%`, penghematan `Native Heap` `-70,97%`), tabel *Black-Box Testing* Formula `(2.1)` ($P_{valid} = 9/9 = 100{,}0\%$), serta kuesioner **SUS 10 butir siap sebar** (`Formula (2.2)–(2.5)`) yang dipisahkan jelas dari data simulasi *Toy Walkthrough* ($\overline{\text{SUS}} = 78{,}50$).
   - Catatan presentasi & tanya-jawab sidang akhir `Q37`–`Q42` pada [`aturan/simpan/tahap4.md`](../simpan/tahap4.md) dan pembaruan [`Panduan_Belajar_Dosen.md`](Panduan_Belajar_Dosen.md).
3. **Paket 4B & Paket 4D Opsi 1:**
   - Sisa 5 poin UAT manual (`L51, L52, L53, L62, L71`) pada [`Checklist_Uji_HP_Infinix_Note30.md`](Checklist_Uji_HP_Infinix_Note30.md) masih menunggu pemeriksaan manual Anda di HP Infinix Note 30 (benchmark ARM64 via USB ADB dicatat belum dijalankan karena kabel ADB tidak tersambung).
   - Panduan lengkap unggah aset `.apk` ke GitHub Releases (`gh` CLI & Web UI) tersedia di `laporan_bab4_hasil_pengujian.md` Bagian `4.5`.

---

## 2. Langkah Eksekusi Saat Anda Mengetik `buatkan rilis` (Menuju `v1.6.0`)

1. Memperbarui status 5 poin UAT manual di `Checklist_Uji_HP_Infinix_Note30.md` sesuai laporan uji Anda *(bila ada konfirmasi)*.
2. Menaikkan versi aplikasi di `app/build.gradle.kts` ke `versionCode = 6`, `versionName = "1.6.0"` serta memperbarui `README.md` & log tracking.
3. Menjalankan verifikasi penuh: `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease`.
4. Mengekspor APK ke folder lokal (di-`.gitignore`):
   - `release/VelaPDF-v1.6.0-debug.apk`
   - `release/VelaPDF-v1.6.0-release-unsigned.apk`
   *(beserta checksum SHA-256)*.
5. Merge bersih ke `develop` → checkout `main` tanpa folder `aturan/`, tag **`v1.6.0`**, dan push `develop`, `main`, serta tag `v1.6.0` ke `origin`.
6. Melampirkan APK ke GitHub Release **`v1.6.0`** (dan bila diinginkan melengkapi `v1.5.0`/`v1.4.0` menggunakan `gh release upload` setelah `gh` CLI terpasang & login, atau memberi instruksi seret-lepas 10 detik di GitHub Releases Web UI).

---

> [!IMPORTANT]
> **Menunggu Keputusan Yogi Ario (`@useripx`):**
> - Bila ada temuan atau hasil centang 5 poin terakhir di **Infinix Note 30** (`L51, L52, L53, L62, L71`), silakan tuliskan di chat.
> - Bila semuanya sudah mantap, ketik **`buatkan rilis`** (atau klik **`Proceed`**) untuk memproses rilis penutup **`v1.6.0`**.
