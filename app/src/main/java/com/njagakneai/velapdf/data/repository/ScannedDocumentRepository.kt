package com.njagakneai.velapdf.data.repository

import android.content.Context
import android.net.Uri
import com.njagakneai.velapdf.data.database.HistoryDao
import com.njagakneai.velapdf.data.model.HistoryEntity
import com.njagakneai.velapdf.utils.FileUriHelper
import com.njagakneai.velapdf.utils.PdfPageBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class PersistedScanBundle(
    val historyId: Int = 0,
    val permanentPdfUri: Uri,
    val cachedPageUris: List<Uri>,
    val fileName: String,
    val fileSize: Long,
    val pageCount: Int,
    val relativePath: String
)

/**
 * Repository khusus untuk menyalin URI sementara dari ML Kit Document Scanner secara permanen
 * ke Scoped Storage (`Documents/VelaPDF/`) dan langsung mencatatnya ke Room (`HistoryDao`)
 * di `Dispatchers.IO` agar izin baca tidak hilang dan riwayat langsung muncul di UI.
 */
@Singleton
class ScannedDocumentRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val historyDao: HistoryDao
) {

    suspend fun persistMlKitScanResult(
        scannedPdfUri: Uri?,
        scannedPageUris: List<Uri>,
        prefix: String = "Scan"
    ): Result<PersistedScanBundle> = withContext(Dispatchers.IO) {
        if (scannedPdfUri == null && scannedPageUris.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Tidak ada berkas hasil pindai yang diterima dari pemindai.")
            )
        }

        try {
            val timestamp = System.currentTimeMillis()
            val formattedDate = formatScanTimestamp(timestamp)
            val safePrefix = prefix.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").ifBlank { "Scan" }
            val desiredPdfName = "${safePrefix}_${formattedDate}.pdf"

            // 1. Salin seluruh halaman gambar sementara ke cache FileProvider milik VelaPDF selagi izin URI ML Kit masih aktif
            val cachedPages = scannedPageUris.mapIndexedNotNull { index, pageUri ->
                FileUriHelper.copyUriToCacheProviderUri(
                    context = context,
                    uri = pageUri,
                    prefix = "${safePrefix}_p${index + 1}"
                )
            }

            // 2. Salin PDF sementara ML Kit secara permanen ke Scoped Storage (Documents/VelaPDF/)
            var persistedPdf = scannedPdfUri?.let { tempPdf ->
                FileUriHelper.persistUriToScopedStorage(
                    context = context,
                    sourceUri = tempPdf,
                    desiredFileName = desiredPdfName,
                    mimeType = "application/pdf"
                )
            }

            // Fallback: jika ML Kit hanya mengembalikan gambar halaman atau stream PDF gagal disalin, rakit PDF dari halaman gambar
            if (persistedPdf == null) {
                val sourceImages = cachedPages.ifEmpty { scannedPageUris }
                val tempBuiltPdfUri = PdfPageBuilder.createTempPdfFromImageUris(
                    context = context,
                    imageUris = sourceImages,
                    prefix = safePrefix
                )
                if (tempBuiltPdfUri != null) {
                    persistedPdf = FileUriHelper.persistUriToScopedStorage(
                        context = context,
                        sourceUri = tempBuiltPdfUri,
                        desiredFileName = desiredPdfName,
                        mimeType = "application/pdf"
                    )
                }
            }

            val finalPersisted = persistedPdf ?: return@withContext Result.failure(
                IllegalStateException("Gagal menyimpan hasil pindai secara permanen ke penyimpanan perangkat.")
            )

            // 3. Validasi keterbacaan URI permanen agar bebas Broken URI / SecurityException
            if (!FileUriHelper.isUriReadable(context, finalPersisted.uri)) {
                return@withContext Result.failure(
                    IllegalStateException("Berkas hasil pindai tersimpan tetapi tidak dapat dibaca kembali.")
                )
            }

            val resolvedSize = finalPersisted.fileSize.takeIf { it > 0L }
                ?: FileUriHelper.getFileSize(context, finalPersisted.uri)

            // 4. Langsung catat ke Room Database (history_table) agar otomatis muncul di layar Riwayat/List
            val insertedRowId = historyDao.insertHistoryReturningId(
                HistoryEntity(
                    fileName = finalPersisted.fileName,
                    filePath = finalPersisted.uri.toString(),
                    timestamp = timestamp,
                    fileSize = resolvedSize
                )
            ).toInt()

            val resolvedPageCount = when {
                cachedPages.isNotEmpty() -> cachedPages.size
                scannedPageUris.isNotEmpty() -> scannedPageUris.size
                else -> 1
            }

            Result.success(
                PersistedScanBundle(
                    historyId = insertedRowId,
                    permanentPdfUri = finalPersisted.uri,
                    cachedPageUris = cachedPages,
                    fileName = finalPersisted.fileName,
                    fileSize = resolvedSize,
                    pageCount = resolvedPageCount,
                    relativePath = finalPersisted.relativePath
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Mengubah nama file fisik pada Scoped Storage sekaligus memperbarui nama & URI-nya di Room Database
     * agar daftar Riwayat selalu sinkron tanpa memicu Broken URI.
     */
    suspend fun renameHistoryDocument(
        historyId: Int,
        currentUriString: String,
        currentFileName: String,
        newRawName: String
    ): Result<com.njagakneai.velapdf.utils.PersistedDocumentResult> = withContext(Dispatchers.IO) {
        val normalized = FileUriHelper.validateAndNormalizeRename(newRawName, currentFileName)
            .getOrElse { return@withContext Result.failure(it) }

        if (normalized.equals(currentFileName, ignoreCase = false)) {
            val currentUri = runCatching { Uri.parse(currentUriString) }.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("URI berkas tidak valid."))
            return@withContext Result.success(
                com.njagakneai.velapdf.utils.PersistedDocumentResult(
                    uri = currentUri,
                    fileName = currentFileName,
                    fileSize = FileUriHelper.getFileSize(context, currentUri),
                    relativePath = "Documents/VelaPDF/$currentFileName"
                )
            )
        }

        val currentUri = runCatching { Uri.parse(currentUriString) }.getOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("URI berkas tidak valid."))

        if (!FileUriHelper.isUriReadable(context, currentUri)) {
            return@withContext Result.failure(
                IllegalStateException("Berkas fisik tidak ditemukan sehingga tidak dapat diubah namanya.")
            )
        }

        val renamed = FileUriHelper.renameDocumentInScopedStorage(
            context = context,
            currentUri = currentUri,
            newDisplayName = normalized
        ) ?: return@withContext Result.failure(
            IllegalStateException("Gagal mengubah nama berkas di penyimpanan perangkat.")
        )

        if (historyId > 0) {
            historyDao.updateHistoryNameAndPath(
                id = historyId,
                newFileName = renamed.fileName,
                newFilePath = renamed.uri.toString()
            )
        }

        Result.success(renamed)
    }

    companion object {
        internal fun formatScanTimestamp(epochMillis: Long): String {
            return SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(epochMillis))
        }
    }
}
