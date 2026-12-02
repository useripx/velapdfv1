package com.njagakneai.velapdf.data.archive

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.njagakneai.velapdf.domain.archive.ArchiveCategory
import com.njagakneai.velapdf.domain.archive.ArchiveResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pengelola pengarsipan otomatis 100% luring ke `Documents/VelaPDF/<Kategori>/`.
 * Mematuhi Scoped Storage (API 29+ via `MediaStore.Files`, API 26-28 via `DIRECTORY_DOCUMENTS`)
 * tanpa izin `MANAGE_EXTERNAL_STORAGE`.
 */
@Singleton
class AutoArchiveManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun archiveDocument(
        sourceUriString: String,
        originalFileName: String,
        category: ArchiveCategory,
        mimeType: String = "application/pdf"
    ): ArchiveResult = withContext(Dispatchers.IO) {
        val relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF/${category.folderName}"
        val sanitizedName = sanitizeFileName(originalFileName, mimeType)

        if (sourceUriString.isBlank()) {
            return@withContext ArchiveResult(
                category = category,
                archivedUri = null,
                relativePath = relativeFolder,
                archivedFileName = sanitizedName
            )
        }

        val sourceUri = runCatching { Uri.parse(sourceUriString) }.getOrNull()
            ?: return@withContext ArchiveResult(category, null, relativeFolder, sanitizedName)

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                archiveViaMediaStore(sourceUri, sanitizedName, category, relativeFolder, mimeType)
            } else {
                archiveLegacyPublicStorage(sourceUri, sanitizedName, category, relativeFolder)
            }
        } catch (_: Exception) {
            ArchiveResult(
                category = category,
                archivedUri = null,
                relativePath = relativeFolder,
                archivedFileName = sanitizedName
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun archiveViaMediaStore(
        sourceUri: Uri,
        desiredName: String,
        category: ArchiveCategory,
        relativeFolder: String,
        mimeType: String
    ): ArchiveResult {
        val resolver = context.contentResolver
        val finalName = resolveUniqueMediaStoreName(relativeFolder, desiredName)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativeFolder/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val collection = MediaStore.Files.getContentUri("external")
        val targetUri = resolver.insert(collection, values)
            ?: return ArchiveResult(category, null, relativeFolder, finalName)

        return try {
            val copied = resolver.openInputStream(sourceUri)?.use { input ->
                resolver.openOutputStream(targetUri)?.use { output ->
                    input.copyTo(output)
                    true
                } ?: false
            } ?: false

            if (!copied) {
                resolver.delete(targetUri, null, null)
                ArchiveResult(category, null, relativeFolder, finalName)
            } else {
                val publishValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(targetUri, publishValues, null, null)
                ArchiveResult(
                    category = category,
                    archivedUri = targetUri.toString(),
                    relativePath = "$relativeFolder/$finalName",
                    archivedFileName = finalName
                )
            }
        } catch (e: Exception) {
            runCatching { resolver.delete(targetUri, null, null) }
            ArchiveResult(category, null, relativeFolder, finalName)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun resolveUniqueMediaStoreName(relativeFolder: String, desiredName: String): String {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns.DISPLAY_NAME)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"

        fun exists(name: String): Boolean {
            resolver.query(
                collection,
                projection,
                selection,
                arrayOf("$relativeFolder%", name),
                null
            )?.use { cursor ->
                return cursor.count > 0
            }
            return false
        }

        if (!exists(desiredName)) return desiredName

        val dotIndex = desiredName.lastIndexOf('.')
        val base = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
        val ext = if (dotIndex > 0) desiredName.substring(dotIndex) else ""
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        var candidate = "${base}_$stamp$ext"
        var index = 1
        while (exists(candidate) && index <= 50) {
            candidate = "${base}_${stamp}_$index$ext"
            index++
        }
        return candidate
    }

    @Suppress("DEPRECATION")
    private fun archiveLegacyPublicStorage(
        sourceUri: Uri,
        desiredName: String,
        category: ArchiveCategory,
        relativeFolder: String
    ): ArchiveResult {
        val docsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val targetDir = File(docsRoot, "VelaPDF/${category.folderName}")
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }

        var destFile = File(targetDir, desiredName)
        if (destFile.exists()) {
            val dotIndex = desiredName.lastIndexOf('.')
            val base = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
            val ext = if (dotIndex > 0) desiredName.substring(dotIndex) else ""
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            destFile = File(targetDir, "${base}_$stamp$ext")
            var index = 1
            while (destFile.exists() && index <= 50) {
                destFile = File(targetDir, "${base}_${stamp}_$index$ext")
                index++
            }
        }

        val copied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
                true
            }
        } ?: false

        return if (copied) {
            ArchiveResult(
                category = category,
                archivedUri = Uri.fromFile(destFile).toString(),
                relativePath = "$relativeFolder/${destFile.name}",
                archivedFileName = destFile.name
            )
        } else {
            ArchiveResult(category, null, relativeFolder, desiredName)
        }
    }

    internal fun sanitizeFileName(rawName: String, mimeType: String): String {
        val cleaned = rawName
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "VelaPDF_${System.currentTimeMillis()}" }

        val hasExtension = cleaned.contains('.')
        if (hasExtension) return cleaned
        return when {
            mimeType.contains("pdf", ignoreCase = true) -> "$cleaned.pdf"
            mimeType.contains("jpeg", ignoreCase = true) || mimeType.contains("jpg", ignoreCase = true) -> "$cleaned.jpg"
            mimeType.contains("png", ignoreCase = true) -> "$cleaned.png"
            else -> "$cleaned.pdf"
        }
    }
}
