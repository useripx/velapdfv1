package com.njagakneai.velapdf.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Helper luring untuk merakit dan merender halaman PDF menggunakan Android PdfDocument & PdfRenderer.
 */
object PdfPageBuilder {

    data class EditablePdfPage(
        val id: Long,
        val bitmap: Bitmap,
        val rotationDegrees: Int = 0
    )

    fun createTempPdfFromImageUris(
        context: Context,
        imageUris: List<Uri>,
        prefix: String = "scan_temp"
    ): Uri? {
        if (imageUris.isEmpty()) return null
        val bitmaps = mutableListOf<Bitmap>()
        try {
            for (uri in imageUris) {
                val bmp = decodeScaledBitmap(context, uri, maxDimension = 1800) ?: continue
                bitmaps.add(bmp)
            }
            if (bitmaps.isEmpty()) return null

            val outDir = File(context.cacheDir, "pdf_temp").apply { mkdirs() }
            val outFile = File(outDir, "${prefix}_${System.currentTimeMillis()}.pdf")
            writeBitmapsToPdfStream(bitmaps.map { it to 0 }, FileOutputStream(outFile))
            return FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        } catch (_: Exception) {
            return null
        } finally {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    fun renderPdfPages(context: Context, pdfUri: Uri, maxWidthPx: Int = 1400): List<Bitmap> {
        val result = mutableListOf<Bitmap>()
        val pfd = context.contentResolver.openFileDescriptor(pdfUri, "r") ?: return emptyList()
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                for (index in 0 until renderer.pageCount) {
                    renderer.openPage(index).use { page ->
                        val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(1f, 2.5f)
                        val targetW = (page.width * scale).toInt().coerceAtLeast(1)
                        val targetH = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bitmap)
                    }
                }
            }
        }
        return result
    }

    fun saveBitmapToTempPngUri(context: Context, bitmap: Bitmap, pageIndex: Int): Uri? {
        return try {
            val dir = File(context.cacheDir, "pdf_edit_pages").apply { mkdirs() }
            val file = File(dir, "page_${pageIndex}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun saveEditedPagesToPdf(
        context: Context,
        pages: List<Pair<Bitmap, Int>>,
        fileNamePrefix: String = "VelaPDF_Edited"
    ): Uri? {
        if (pages.isEmpty()) return null
        val sanitizedPrefix = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_.-]"), "_").ifBlank { "VelaPDF_Edited" }
        val fileName = "${sanitizedPrefix}_${System.currentTimeMillis()}.pdf"
        val relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/VelaPDF"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativeFolder/")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return null
            try {
                val outStream = resolver.openOutputStream(uri) ?: run {
                    resolver.delete(uri, null, null)
                    return null
                }
                writeBitmapsToPdfStream(pages, outStream)
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                    null,
                    null
                )
                uri
            } catch (_: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                null
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "VelaPDF"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            writeBitmapsToPdfStream(pages, FileOutputStream(outFile))
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int = 1800): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun writeBitmapsToPdfStream(
        pages: List<Pair<Bitmap, Int>>,
        outputStream: java.io.OutputStream
    ) {
        val pdfDocument = PdfDocument()
        try {
            pages.forEachIndexed { index, (rawBitmap, rotationDegrees) ->
                val rotated = if (rotationDegrees % 360 != 0) {
                    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                    Bitmap.createBitmap(
                        rawBitmap,
                        0,
                        0,
                        rawBitmap.width,
                        rawBitmap.height,
                        matrix,
                        true
                    )
                } else {
                    rawBitmap
                }
                val pageInfo = PdfDocument.PageInfo.Builder(
                    rotated.width.coerceAtLeast(1),
                    rotated.height.coerceAtLeast(1),
                    index + 1
                ).create()
                val page = pdfDocument.startPage(pageInfo)
                page.canvas.drawColor(Color.WHITE)
                page.canvas.drawBitmap(rotated, 0f, 0f, null)
                pdfDocument.finishPage(page)
                if (rotated !== rawBitmap && !rotated.isRecycled) {
                    rotated.recycle()
                }
            }
            outputStream.use { out ->
                pdfDocument.writeTo(out)
            }
        } finally {
            pdfDocument.close()
        }
    }
}
