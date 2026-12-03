package com.njagakneai.velapdf.data.search

import android.content.Context
import android.net.Uri
import com.njagakneai.velapdf.data.database.AnalysisHistoryDao
import com.njagakneai.velapdf.data.model.AnalysisHistoryEntity
import com.njagakneai.velapdf.domain.archive.ArchiveCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ContentSearchMatch(
    val entity: AnalysisHistoryEntity,
    val matchSnippet: String,
    val matchReason: String
)

/**
 * Pengelola pencarian berbasis isi (Content-Based Search) menggunakan Room FTS4
 * beserta validasi ketersediaan berkas fisik (*Broken URI handling*).
 */
@Singleton
class ContentSearchManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analysisHistoryDao: AnalysisHistoryDao
) {

    suspend fun search(
        rawQuery: String,
        fallbackHistory: List<AnalysisHistoryEntity> = emptyList(),
        categoryFilter: ArchiveCategory? = null
    ): List<ContentSearchMatch> = withContext(Dispatchers.IO) {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) {
            return@withContext filterByCategory(fallbackHistory, categoryFilter).map { entity ->
                ContentSearchMatch(
                    entity = entity,
                    matchSnippet = entity.conclusionText.ifBlank { entity.summaryText }.take(160),
                    matchReason = "Ringkasan tersimpan"
                )
            }
        }

        val ftsQuery = buildFtsQuery(trimmed)
        val matchedEntities = if (ftsQuery.isNotBlank()) {
            runCatching { analysisHistoryDao.searchByContentFts(ftsQuery) }
                .getOrElse { filterFallback(fallbackHistory, trimmed) }
        } else {
            filterFallback(fallbackHistory, trimmed)
        }

        filterByCategory(matchedEntities, categoryFilter).map { entity ->
            val (snippet, reason) = extractMatchSnippet(entity, trimmed)
            ContentSearchMatch(
                entity = entity,
                matchSnippet = snippet,
                matchReason = reason
            )
        }
    }

    suspend fun isUriAccessible(uriString: String): Boolean = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext false
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext false
        return@withContext when (uri.scheme?.lowercase()) {
            "file" -> {
                val path = uri.path ?: return@withContext false
                File(path).exists()
            }
            "content" -> {
                runCatching {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                }.getOrDefault(false)
            }
            else -> false
        }
    }

    suspend fun removeBrokenEntry(historyId: Int) = withContext(Dispatchers.IO) {
        analysisHistoryDao.deleteById(historyId)
    }

    companion object {
        internal fun filterByCategory(
            entities: List<AnalysisHistoryEntity>,
            categoryFilter: ArchiveCategory?
        ): List<AnalysisHistoryEntity> {
            if (categoryFilter == null) return entities
            return entities.filter { entity ->
                ArchiveCategory.fromFolderName(entity.archiveCategory) == categoryFilter
            }
        }

        internal fun buildFtsQuery(rawQuery: String): String {
            val tokens = rawQuery
                .trim()
                .split(Regex("\\s+"))
                .map { it.replace(Regex("[^\\p{L}\\p{N}_-]"), "") }
                .filter { it.isNotBlank() }
            if (tokens.isEmpty()) return ""
            return tokens.joinToString(" ") { "$it*" }
        }

        internal fun filterFallback(
            history: List<AnalysisHistoryEntity>,
            rawQuery: String
        ): List<AnalysisHistoryEntity> {
            val tokens = rawQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) return history
            return history.filter { entity ->
                val haystack = buildString {
                    append(entity.documentTitle).append(' ')
                    append(entity.documentType).append(' ')
                    append(entity.dominantTopic).append(' ')
                    append(entity.archiveCategory).append(' ')
                    append(entity.topKeywords).append(' ')
                    append(entity.summaryText).append(' ')
                    append(entity.conclusionText).append(' ')
                    append(entity.cleanedContentText)
                }.lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }

        internal fun extractMatchSnippet(
            entity: AnalysisHistoryEntity,
            rawQuery: String
        ): Pair<String, String> {
            val tokens = rawQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            val sources = listOf(
                "Cocok pada isi dokumen" to entity.cleanedContentText,
                "Cocok pada ringkasan" to entity.summaryText,
                "Cocok pada kesimpulan" to entity.conclusionText,
                "Cocok pada kata kunci" to entity.topKeywords,
                "Cocok pada kategori/judul" to "${entity.documentTitle} (${entity.archiveCategory})"
            )

            for ((reason, text) in sources) {
                if (text.isBlank()) continue
                val lower = text.lowercase()
                val hitToken = tokens.firstOrNull { lower.contains(it) } ?: continue
                val hitIndex = lower.indexOf(hitToken)
                val start = (hitIndex - 45).coerceAtLeast(0)
                val end = (hitIndex + 115).coerceAtMost(text.length)
                val prefix = if (start > 0) "..." else ""
                val suffix = if (end < text.length) "..." else ""
                val excerpt = text.substring(start, end).replace(Regex("\\s+"), " ").trim()
                return "$prefix$excerpt$suffix" to reason
            }

            val fallback = entity.conclusionText.ifBlank { entity.summaryText }.take(150)
            return fallback to "Cocok pada metadata"
        }
    }
}
