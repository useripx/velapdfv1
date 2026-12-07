package com.njagakneai.velapdf.domain.changelog

/**
 * Model catatan pembaruan (changelog) luring per versi VelaPDF.
 */
data class ReleaseChangelogEntry(
    val versionCode: Int,
    val versionName: String,
    val title: String,
    val releaseDate: String,
    val highlights: List<String>,
    val quoteOfTheDay: String? = null
)

/**
 * Sumber changelog terpusat (100% luring) untuk pop-up "What's New" 1x setelah update
 * serta tampilan riwayat pembaruan di layar Pengaturan.
 */
object AppChangelogProvider {

    val entries: List<ReleaseChangelogEntry> = listOf(
        ReleaseChangelogEntry(
            versionCode = 14,
            versionName = "2.2.0",
            title = "Perbaikan Kontras Tombol Kembali & Kerapian Layout Material 3",
            releaseDate = "07 Desember 2026",
            highlights = listOf(
                "Tombol Kembali (BackButton) Kontras Tinggi: Seluruh 11 layar kini menggunakan tombol kembali berlatar biru tegas dengan ikon putih tajam dan area sentuh minimal 48dp (nyaman di Light & Dark Mode).",
                "Penataan Ulang Kartu Riwayat & Dialog Pasca-Scan: Judul berkas di layar Riwayat kini tampil lega penuh, sementara pilihan tindakan setelah scan ditata dalam baris & kolom proporsional.",
                "Kerapian Spacing, Header & Insets Layar: Tombol simpan di Edit Dokumen dipindah ke bar bawah tetap (navigationBarsPadding), tipografi header diseragamkan, dan jarak tepi bawah seluruh daftar diamankan dari bar navigasi sistem."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 13,
            versionName = "2.1.0",
            title = "Ubah Nama File (Rename) & Potong (Crop) Interaktif",
            releaseDate = "07 Desember 2026",
            highlights = listOf(
                "Ubah Nama File (Rename) Lintas Scoped Storage & Room: Ganti nama berkas langsung dari daftar Riwayat maupun tepat setelah proses scan selesai dengan validasi otomatis penjaga ekstensi .pdf tanpa menyebabkan Broken URI.",
                "Potong (Crop) & Rotasi Interaktif: Edit ulang halaman gambar dari galeri maupun hasil scan dengan bingkai potong 4 sudut yang dapat digeser dan tombol Putar 90° sebelum dikonversi ke PDF.",
                "ML Kit Scanner Mode Penuh: Seluruh titik pemindaian kini aktif dalam SCANNER_MODE_FULL (crop, rotate, clean, dan filter bawaan)."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 12,
            versionName = "2.0.0",
            title = "VelaPDF 2.0: Simpan Scan Permanen Otomatis, Share Target & Navigasi Baru",
            releaseDate = "07 Desember 2026",
            quoteOfTheDay = "Any good leader is a learn-it-all, not a know-it-all. — Calvin Butler.",
            highlights = listOf(
                "Simpan Otomatis Hasil Scan ke Riwayat & Scoped Storage: Setiap dokumen hasil ML Kit Document Scanner kini langsung disalin permanen ke Documents/VelaPDF/ dan otomatis muncul di layar Riwayat tanpa risiko hilang atau Broken URI.",
                "Aksi Cepat dari Layar Riwayat: Buka/Edit PDF di penampil bawaan, atau teruskan langsung ke ASK Vela, Merge PDF, dan PDF to Image.",
                "Share Target Langsung dari Aplikasi Lain: Bagikan gambar atau PDF dari WhatsApp, Galeri, atau File Manager ke VelaPDF dan langsung pilih aksi (Gambar ke PDF, Ekstrak Teks OCR, Merge PDF, PDF to Image, atau Buka di VelaPDF).",
                "Urutan Navigasi Baru & Perbaikan Insets: Posisi tombol Scan berada tepat di tengah (Beranda • Cari • Scan • ASK Vela • Settings), dan tombol bawah Edit OCR / Edit PDF aman dari bar navigasi sistem."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 11,
            versionName = "1.10.0",
            title = "PDF Viewer & Editor Bawaan (CamScanner-style) + Perbaikan UI",
            releaseDate = "03 Desember 2026",
            highlights = listOf(
                "PDF Viewer & Editor Bawaan: Tambahan tombol 'Edit PDF' di sebelah 'Edit OCR' setelah scan untuk melihat, memperbesar, memutar 90°, memotong/filter ulang halaman, mengurutkan, menghapus, atau menambah halaman PDF secara 100% luring.",
                "Perbaikan Error Buka PDF Hasil Scan: Arsip hasil pindai kamera kini selalu tersimpan sebagai berkas PDF valid dan dibuka langsung dengan PDF Viewer bawaan VelaPDF.",
                "Salin Sebagian Teks Ringkasan: Teks di kotak Ringkasan Isi & Perwakilan Halaman kini dapat ditahan (long-press) untuk memilih dan menyalin sebagian teks.",
                "Perbaikan Kontras Tombol 'Kembali ke Beranda': Tombol pada layar Konversi Berhasil kini tampil jelas di Light Mode maupun Dark Mode."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 10,
            versionName = "1.9.1",
            title = "Perataan Menu Bawah Beranda (Tab Cari)",
            releaseDate = "03 Desember 2026",
            highlights = listOf(
                "Perapian Bottom Navigation Bar: Label tab 'Cari File' diringkas menjadi 'Cari' dengan gaya labelSmall satu baris agar sejajar rapi di tengah bersama tab Beranda, Scan, ASK Vela, dan Settings."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 9,
            versionName = "1.9.0",
            title = "Menu & Layar Khusus Cari File Berbasis Isi (FTS4)",
            releaseDate = "03 Desember 2026",
            highlights = listOf(
                "Menu & Layar Khusus Cari File & Arsip: Hadir tab 'Cari File', ikon kaca pembesar di Beranda, dan kartu fitur utama untuk langsung mencari berkas berdasarkan isi dokumen (cth: sertifikat, KTP, SK), bukan sekadar nama file.",
                "Filter 6 Folder Arsip Scoped Storage: Saring cepat dokumen di Documents/VelaPDF/<Kategori>/ lengkap dengan jumlah berkas per folder.",
                "Aksi File-First: Ketuk kartu atau tombol 'Buka File' untuk langsung membuka berkas PDF (dengan deteksi Broken URI), atau 'Lihat Ringkasan' untuk membuka detail NLP."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 8,
            versionName = "1.8.0",
            title = "Pengarsipan Otomatis, Pencarian Isi FTS4 & What's New",
            releaseDate = "02 Desember 2026",
            highlights = listOf(
                "Pengarsipan Otomatis 6 Folder: Hasil analisis dokumen kini otomatis diarsipkan ke Documents/VelaPDF/<Kategori>/ (Administrasi_Sekolah, Perangkat_Pembelajaran, Evaluasi_dan_Asesmen, Identitas_dan_Sertifikat, Laporan_Kegiatan, dan Lainnya) sesuai Scoped Storage.",
                "Pencarian Berbasis Isi (Room FTS4): Cari dokumen berdasarkan kata kunci di dalam isi teks OCR/PDF (bukan hanya judul file), lengkap dengan cuplikan kalimat yang cocok.",
                "Deteksi Berkas Hilang (Broken URI): Jika file arsip dihapus dari File Manager, aplikasi menampilkan peringatan aman dan menawarkan pembersihan indeks.",
                "Pop-up What's New & Menu Pengaturan: Ringkasan pembaruan tampil otomatis 1x setelah update dan dapat dibuka ulang kapan saja di menu Pengaturan."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 7,
            versionName = "1.7.0",
            title = "Auto-Archiving 6 Folder & Pencarian Berbasis Isi FTS4",
            releaseDate = "02 Desember 2026",
            highlights = listOf(
                "Pengarsipan otomatis ke 6 sub-folder Documents/VelaPDF/<Kategori>/ tanpa izin MANAGE_EXTERNAL_STORAGE.",
                "Pencarian isi dokumen cepat menggunakan Room @Fts4 (migrasi database v2 -> v3) + cuplikan kecocokan.",
                "Validasi Broken URI dan peningkatan kontras badge arsip pada Ringkasan & Kesimpulan."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 6,
            versionName = "1.6.0",
            title = "Sinkronisasi Riwayat & Finalisasi Audit UI",
            releaseDate = "02 Desember 2026",
            highlights = listOf(
                "Tombol ikon Riwayat di layar Image to PDF, Merge PDF, dan PDF to Image kini terhubung langsung ke Riwayat Konversi.",
                "Penambahan imePadding pada kolom nama berkas agar tidak tertutup keyboard."
            )
        ),
        ReleaseChangelogEntry(
            versionCode = 5,
            versionName = "1.5.0",
            title = "Ekstraktor Hibrida iText7 + ML Kit OCR & Polish UI",
            releaseDate = "12 November 2026",
            highlights = listOf(
                "Ekstraksi hibrida cepat iText7 + fallback ML Kit OCR on-device (100% luring).",
                "Perbaikan tata letak PDF to Image dan tombol Kembali ke Beranda pada Riwayat Konversi."
            )
        )
    )

    fun latestEntryFor(currentVersionCode: Int): ReleaseChangelogEntry {
        return entries.firstOrNull { it.versionCode <= currentVersionCode } ?: entries.first()
    }

    fun shouldShowWhatsNew(lastSeenVersionCode: Int, currentVersionCode: Int): Boolean {
        if (currentVersionCode <= 0) return false
        return lastSeenVersionCode < currentVersionCode
    }
}
