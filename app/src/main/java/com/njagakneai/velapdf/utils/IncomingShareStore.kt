package com.njagakneai.velapdf.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ShareKind {
    IMAGE,
    PDF
}

data class SharedPayload(
    val uris: List<Uri>,
    val kind: ShareKind
)

/**
 * Penampung payload berkas yang dibagikan dari aplikasi lain (ACTION_SEND / SEND_MULTIPLE / VIEW)
 * agar tetap aman 100% luring dan langsung diarahkan ke fitur pilihan pengguna.
 */
object IncomingShareStore {

    private val _pendingShare = MutableStateFlow<SharedPayload?>(null)
    val pendingShare: StateFlow<SharedPayload?> = _pendingShare.asStateFlow()

    private val _pendingImageToPdfUris = MutableStateFlow<List<Uri>>(emptyList())
    private val _pendingMergePdfUris = MutableStateFlow<List<Uri>>(emptyList())
    private val _pendingPdfToImageUri = MutableStateFlow<Uri?>(null)
    private val _pendingAskVelaPdfUri = MutableStateFlow<Uri?>(null)

    fun handleIntent(context: Context, intent: Intent?) {
        val payload = extractFromIntent(context, intent) ?: return
        _pendingShare.value = payload
    }

    fun dismissPendingShare() {
        _pendingShare.value = null
    }

    fun queueForImageToPdf(uris: List<Uri>) {
        _pendingImageToPdfUris.value = uris
        _pendingShare.value = null
    }

    fun consumeImageToPdfUris(): List<Uri> {
        val list = _pendingImageToPdfUris.value
        _pendingImageToPdfUris.value = emptyList()
        return list
    }

    fun queueForMergePdf(uris: List<Uri>) {
        _pendingMergePdfUris.value = uris
        _pendingShare.value = null
    }

    fun consumeMergePdfUris(): List<Uri> {
        val list = _pendingMergePdfUris.value
        _pendingMergePdfUris.value = emptyList()
        return list
    }

    fun queueForPdfToImage(uri: Uri) {
        _pendingPdfToImageUri.value = uri
        _pendingShare.value = null
    }

    fun consumePdfToImageUri(): Uri? {
        val uri = _pendingPdfToImageUri.value
        _pendingPdfToImageUri.value = null
        return uri
    }

    fun queueForAskVelaPdf(uri: Uri) {
        _pendingAskVelaPdfUri.value = uri
        _pendingShare.value = null
    }

    fun consumeAskVelaPdfUri(): Uri? {
        val uri = _pendingAskVelaPdfUri.value
        _pendingAskVelaPdfUri.value = null
        return uri
    }

    internal fun extractFromIntent(context: Context, intent: Intent?): SharedPayload? {
        if (intent == null) return null
        val action = intent.action ?: return null

        val uris: List<Uri> = when (action) {
            Intent.ACTION_SEND -> {
                val extraUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                listOfNotNull(extraUri ?: intent.data)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                list?.filterNotNull().orEmpty()
            }
            Intent.ACTION_VIEW -> {
                listOfNotNull(intent.data)
            }
            else -> emptyList()
        }

        if (uris.isEmpty()) return null

        val mime = intent.type?.lowercase().orEmpty()
        val firstMime = runCatching { context.contentResolver.getType(uris.first())?.lowercase() }.getOrNull().orEmpty()
        val firstName = uris.first().toString().lowercase()

        val isPdf = mime == "application/pdf" ||
            firstMime == "application/pdf" ||
            firstName.endsWith(".pdf")

        val isImage = mime.startsWith("image/") || firstMime.startsWith("image/")

        return when {
            isPdf -> SharedPayload(uris = uris, kind = ShareKind.PDF)
            isImage -> SharedPayload(uris = uris, kind = ShareKind.IMAGE)
            else -> null
        }
    }
}
