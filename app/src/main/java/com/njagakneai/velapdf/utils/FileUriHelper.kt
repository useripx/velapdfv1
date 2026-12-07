package com.njagakneai.velapdf.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

data class PersistedDocumentResult(
    val uri: Uri,
    val fileName: String,
    val fileSize: Long,
    val relativePath: String
)

object FileUriHelper {

    fun sanitizeFileName(
        rawName: String,
        defaultPrefix: String = "Dokumen",
        requiredExtension: String? = null
    ): String {
        val trimmedRaw = rawName.trim()
        val desiredExt = requiredExtension?.trim()?.removePrefix(".")?.lowercase()
        val rawStem = if (!desiredExt.isNullOrBlank() &&
            trimmedRaw.endsWith(".$desiredExt", ignoreCase = true)
        ) {
            trimmedRaw.dropLast(desiredExt.length + 1)
        } else {
            trimmedRaw.substringBeforeLast('.', trimmedRaw)
        }
        val cleanStem = rawStem
            .replace(Regex("[^\\p{L}\\p{N}_.-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.')
            .ifBlank { "${defaultPrefix}_${System.currentTimeMillis()}" }

        return if (!desiredExt.isNullOrBlank()) {
            "$cleanStem.$desiredExt"
        } else {
            val existingExt = trimmedRaw.substringAfterLast('.', "").lowercase()
                .replace(Regex("[^a-z0-9]"), "")
            if (existingExt.isNotBlank() && trimmedRaw.contains('.')) {
                "$cleanStem.$existingExt"
            } else {
                cleanStem
            }
        }
    }

    /**
     * Validasi & normalisasi nama file baru untuk fitur Rename:
     * - Tidak boleh kosong/spasi saja atau hanya karakter tidak valid.
     * - Otomatis menjaga ekstensi asli (default `.pdf` jika berkas PDF).
     */
    fun validateAndNormalizeRename(
        rawInput: String,
        existingFileName: String
    ): Result<String> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama file tidak boleh kosong."))
        }
        val existingExt = existingFileName.substringAfterLast('.', "")
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .ifBlank { "pdf" }

        val withoutDupExt = if (trimmed.endsWith(".$existingExt", ignoreCase = true)) {
            trimmed.dropLast(existingExt.length + 1)
        } else {
            trimmed
        }
        val cleanStem = withoutDupExt
            .replace(Regex("[^\\p{L}\\p{N}_\\- ]"), "_")
            .replace(Regex("\\s+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.', '-')

        if (cleanStem.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama file harus mengandung huruf atau angka yang valid."))
        }
        return Result.success("$cleanStem.$existingExt")
    }

    /**
     * Mengubah nama berkas asli pada Scoped Storage (MediaStore API 29+ / Documents/VelaPDF API 26-28)
     * dan mengembalikan URI baru yang terjamin masih dapat dibaca (bebas Broken URI).
     */
    fun renameDocumentInScopedStorage(
        context: Context,
        currentUri: Uri,
        newDisplayName: String,
        mimeTypeHint: String? = null
    ): PersistedDocumentResult? {
        val mime = mimeTypeHint ?: when {
            newDisplayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            newDisplayName.endsWith(".png", ignoreCase = true) -> "image/png"
            newDisplayName.endsWith(".webp", ignoreCase = true) -> "image/webp"
            newDisplayName.endsWith(".jpg", ignoreCase = true) || newDisplayName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            newDisplayName.endsWith(".zip", ignoreCase = true) -> "application/zip"
            else -> "application/pdf"
        }

        // 1. Coba rename in-place pada MediaStore (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            currentUri.scheme == "content" &&
            currentUri.authority == MediaStore.AUTHORITY
        ) {
            val resolver = context.contentResolver
            val uniqueName = resolveUniqueMediaStoreName(
                context = context,
                relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF",
                desiredName = newDisplayName
            )
            val updated = runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, uniqueName)
                }
                resolver.update(currentUri, values, null, null) > 0
            }.getOrDefault(false)

            if (updated && isUriReadable(context, currentUri)) {
                val size = getFileSize(context, currentUri)
                return PersistedDocumentResult(
                    uri = currentUri,
                    fileName = uniqueName,
                    fileSize = size,
                    relativePath = "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF/$uniqueName"
                )
            }
        }

        // 2. Fallback aman: salin ke Scoped Storage dengan nama baru, lalu hapus berkas lama bila milik aplikasi
        val persisted = persistUriToScopedStorage(
            context = context,
            sourceUri = currentUri,
            desiredFileName = newDisplayName,
            mimeType = mime
        ) ?: return null

        if (!isUriReadable(context, persisted.uri)) {
            return null
        }

        // Hapus file lama hanya jika URI berbeda dan berhasil disalin
        if (persisted.uri != currentUri) {
            runCatching {
                when (currentUri.scheme?.lowercase()) {
                    "content" -> context.contentResolver.delete(currentUri, null, null)
                    "file" -> currentUri.path?.let { File(it).delete() }
                }
            }
        }

        return persisted
    }

    fun getFileName(context: Context, uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index != -1) {
                            result = cursor.getString(index)
                        }
                    }
                }
            }
        }
        if (result.isNullOrBlank()) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result?.takeIf { it.isNotBlank() } ?: "file_${System.currentTimeMillis()}"
    }

    fun getFileSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            val path = uri.path ?: return 0L
            return runCatching { File(path).length().coerceAtLeast(0L) }.getOrDefault(0L)
        }
        if (uri.scheme == "content") {
            val queried = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx != -1 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                    } else -1L
                } ?: -1L
            }.getOrDefault(-1L)
            if (queried > 0L) return queried

            return runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    pfd.statSize.coerceAtLeast(0L)
                } ?: 0L
            }.getOrDefault(0L)
        }
        return 0L
    }

    fun isUriReadable(context: Context, uri: Uri): Boolean {
        return when (uri.scheme?.lowercase()) {
            "file" -> {
                val path = uri.path ?: return false
                val f = File(path)
                f.exists() && f.canRead() && f.length() > 0L
            }
            "content" -> {
                runCatching {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                }.getOrDefault(false)
            }
            else -> false
        }
    }

    fun openInputStreamSafe(context: Context, uri: Uri): InputStream? {
        return when (uri.scheme?.lowercase()) {
            "file" -> {
                val path = uri.path ?: return null
                runCatching { FileInputStream(File(path)) }.getOrNull()
            }
            "content" -> {
                runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            }
            else -> null
        }
    }

    fun openParcelFileDescriptorSafe(context: Context, uri: Uri): ParcelFileDescriptor? {
        return when (uri.scheme?.lowercase()) {
            "file" -> {
                val path = uri.path ?: return null
                val file = File(path)
                if (!file.exists()) return null
                runCatching {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                }.getOrNull()
            }
            "content" -> {
                runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
            }
            else -> null
        }
    }

    fun copyUriToCache(context: Context, uri: Uri): Uri? {
        return try {
            val fileName = sanitizeFileName(getFileName(context, uri), defaultPrefix = "cache")
            val uniqueFileName = "${UUID.randomUUID()}_$fileName"
            val cacheFile = File(context.cacheDir, uniqueFileName)

            openInputStreamSafe(context, uri)?.use { input ->
                FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            if (!cacheFile.exists() || cacheFile.length() == 0L) return null
            Uri.fromFile(cacheFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun copyUriToCacheProviderUri(
        context: Context,
        uri: Uri,
        prefix: String = "scan_page",
        extension: String = "jpg"
    ): Uri? {
        return try {
            val scanCacheDir = File(context.cacheDir, "images").apply { mkdirs() }
            val outFile = File(scanCacheDir, "${prefix}_${UUID.randomUUID()}.$extension")
            openInputStreamSafe(context, uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (!outFile.exists() || outFile.length() == 0L) return null
            FileProvider.getUriForFile(context, "${context.packageName}.provider", outFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menyalin stream dari URI sementara (mis. ML Kit Document Scanner) secara permanen
     * ke Scoped Storage `Documents/VelaPDF/` (MediaStore.Files pada API 29+, DIRECTORY_DOCUMENTS pada API 26-28).
     */
    fun persistUriToScopedStorage(
        context: Context,
        sourceUri: Uri,
        desiredFileName: String,
        mimeType: String = "application/pdf",
        subFolder: String = ""
    ): PersistedDocumentResult? {
        val ext = when {
            mimeType.equals("application/pdf", ignoreCase = true) -> "pdf"
            mimeType.equals("image/png", ignoreCase = true) -> "png"
            mimeType.startsWith("image/", ignoreCase = true) -> "jpg"
            else -> null
        }
        val cleanName = sanitizeFileName(desiredFileName, defaultPrefix = "Scan", requiredExtension = ext)
        val cleanSub = subFolder.trim().trim('/').replace(Regex("[^\\p{L}\\p{N}_-]"), "")
        val relativeFolder = if (cleanSub.isBlank()) {
            "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF"
        } else {
            "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF/$cleanSub"
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            persistStreamViaMediaStore(
                context = context,
                desiredName = cleanName,
                mimeType = mimeType,
                relativeFolder = relativeFolder
            ) { outputStream ->
                openInputStreamSafe(context, sourceUri)?.use { input ->
                    input.copyTo(outputStream)
                } ?: -1L
            }
        } else {
            persistStreamLegacyPublicDir(
                context = context,
                desiredName = cleanName,
                cleanSub = cleanSub,
                relativeFolder = relativeFolder
            ) { outputStream ->
                openInputStreamSafe(context, sourceUri)?.use { input ->
                    input.copyTo(outputStream)
                } ?: -1L
            }
        }
    }

    fun persistTempFileToScopedStorage(
        context: Context,
        tempFile: File,
        desiredFileName: String,
        mimeType: String = "application/pdf",
        subFolder: String = ""
    ): PersistedDocumentResult? {
        if (!tempFile.exists() || tempFile.length() <= 0L) return null
        val ext = when {
            mimeType.equals("application/pdf", ignoreCase = true) -> "pdf"
            mimeType.equals("application/zip", ignoreCase = true) -> "zip"
            mimeType.equals("image/png", ignoreCase = true) -> "png"
            mimeType.equals("image/webp", ignoreCase = true) -> "webp"
            mimeType.startsWith("image/", ignoreCase = true) -> "jpg"
            else -> null
        }
        val cleanName = sanitizeFileName(desiredFileName, defaultPrefix = "VelaPDF", requiredExtension = ext)
        val cleanSub = subFolder.trim().trim('/').replace(Regex("[^\\p{L}\\p{N}_-]"), "")
        val relativeFolder = if (cleanSub.isBlank()) {
            "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF"
        } else {
            "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF/$cleanSub"
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            persistStreamViaMediaStore(
                context = context,
                desiredName = cleanName,
                mimeType = mimeType,
                relativeFolder = relativeFolder
            ) { outputStream ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(outputStream)
                }
            }
        } else {
            persistStreamLegacyPublicDir(
                context = context,
                desiredName = cleanName,
                cleanSub = cleanSub,
                relativeFolder = relativeFolder
            ) { outputStream ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(outputStream)
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun persistStreamViaMediaStore(
        context: Context,
        desiredName: String,
        mimeType: String,
        relativeFolder: String,
        writer: (java.io.OutputStream) -> Long
    ): PersistedDocumentResult? {
        val resolver = context.contentResolver
        val finalName = resolveUniqueMediaStoreName(context, relativeFolder, desiredName)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativeFolder/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Files.getContentUri("external")
        val targetUri = resolver.insert(collection, values) ?: return null
        return try {
            val bytesWritten = resolver.openOutputStream(targetUri)?.use { out ->
                writer(out)
            } ?: -1L
            if (bytesWritten <= 0L) {
                runCatching { resolver.delete(targetUri, null, null) }
                null
            } else {
                val publishValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(targetUri, publishValues, null, null)
                PersistedDocumentResult(
                    uri = targetUri,
                    fileName = finalName,
                    fileSize = bytesWritten,
                    relativePath = "$relativeFolder/$finalName"
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            runCatching { resolver.delete(targetUri, null, null) }
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun resolveUniqueMediaStoreName(
        context: Context,
        relativeFolder: String,
        desiredName: String
    ): String {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val stem = desiredName.substringBeforeLast('.', desiredName)
        val ext = desiredName.substringAfterLast('.', "")
        var candidate = desiredName
        var attempt = 1
        while (attempt <= 20) {
            val exists = runCatching {
                resolver.query(
                    collection,
                    arrayOf(MediaStore.MediaColumns._ID),
                    "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf("$relativeFolder/", candidate),
                    null
                )?.use { it.moveToFirst() } ?: false
            }.getOrDefault(false)
            if (!exists) return candidate
            candidate = if (ext.isNotBlank()) "${stem}_$attempt.$ext" else "${stem}_$attempt"
            attempt++
        }
        return if (ext.isNotBlank()) "${stem}_${System.currentTimeMillis()}.$ext" else "${stem}_${System.currentTimeMillis()}"
    }

    private fun persistStreamLegacyPublicDir(
        context: Context,
        desiredName: String,
        cleanSub: String,
        relativeFolder: String,
        writer: (java.io.OutputStream) -> Long
    ): PersistedDocumentResult? {
        return try {
            @Suppress("DEPRECATION")
            val baseDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val targetDir = if (cleanSub.isBlank()) {
                File(baseDir, "VelaPDF")
            } else {
                File(File(baseDir, "VelaPDF"), cleanSub)
            }.apply { mkdirs() }

            val stem = desiredName.substringBeforeLast('.', desiredName)
            val ext = desiredName.substringAfterLast('.', "")
            var outFile = File(targetDir, desiredName)
            var idx = 1
            while (outFile.exists() && idx <= 50) {
                val nextName = if (ext.isNotBlank()) "${stem}_$idx.$ext" else "${stem}_$idx"
                outFile = File(targetDir, nextName)
                idx++
            }

            val bytesWritten = FileOutputStream(outFile).use { out ->
                writer(out)
            }
            if (bytesWritten <= 0L || !outFile.exists()) {
                runCatching { outFile.delete() }
                return null
            }
            val providerUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                outFile
            )
            PersistedDocumentResult(
                uri = providerUri,
                fileName = outFile.name,
                fileSize = outFile.length(),
                relativePath = "$relativeFolder/${outFile.name}"
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getTempCameraUri(context: Context): Uri {
        val imagesDir = File(context.cacheDir, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        val tempFile = File(imagesDir, "camera_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            tempFile
        )
    }

    fun getSafeUri(context: Context, uri: Uri): Uri {
        return if (uri.scheme == "file") {
            try {
                FileProvider.getUriForFile(context, "${context.packageName}.provider", File(uri.path!!))
            } catch (e: Exception) {
                uri
            }
        } else {
            uri
        }
    }
}
