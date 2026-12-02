# Arsip Implementation Plan — Tahap 06: Pop-up "What's New" (1× Setelah Update) & Menu Changelog di Pengaturan

> **STATUS:** **SELESAI DIIMPLEMENTASIKAN (Diarsipkan ke Tahap 06)**  
> **BRANCH KERJA:** `feature/06_whats_new_dan_changelog` (berbasis `develop` pasca `v1.7.0`)  
> **TANGGAL PENYELESAIAN:** 02/12/2026

---

## Ringkasan Realisasi

1. **`AppChangelogProvider.kt` (`domain/changelog/`):** Menyediakan daftar *changelog* luring terstruktur dengan menonjolkan fitur utama `v1.7.0` (*Pengarsipan Otomatis 6 Folder*, *Pencarian Berbasis Isi Room FTS4*, *Deteksi Broken URI*) di rilis terbaru serta fungsi `shouldShowWhatsNew(lastSeenVersionCode, currentVersionCode)`.
2. **`PreferencesManager.kt` & `SettingsViewModel.kt`:** Menambahkan key `LAST_SEEN_VERSION_CODE` pada `DataStore` agar dialog *What's New* hanya tampil 1× per pembaruan `versionCode`.
3. **`WhatsNewDialog.kt`, `DashboardScreen.kt`, & `SettingsScreen.kt`:** Dialog Material 3 scrollable yang otomatis muncul 1× saat masuk `Dashboard` setelah update, dan dapat dibuka ulang kapan saja melalui menu **"Apa yang Baru (What's New)"** di `Pengaturan`.
4. **Verifikasi:** `./gradlew testDebugUnitTest lintDebug assembleDebug` lulus (**33/33 unit test PASS**, termasuk `AppChangelogProviderTest`, **0 lint error / 0 warning**). Uji visual emulator ditunda karena disk `C:` tidak cukup ruang untuk booting AVD.
