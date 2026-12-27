package com.personal.jellyfintv.ui.state

import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.SearchResults

data class VoiceIntent(
    val searchQuery: String,
    val autoPlayTopMatch: Boolean,
    val rawQuery: String,
)

/**
 * Lightweight natural-language voice command parser so phrases like "play The Hobbit"
 * or "watch Planet Earth" strip the verb and launch the best matching title directly.
 */
object VoiceCommandParser {
    private val PLAY_PREFIXES = listOf(
        "play ",
        "watch ",
        "resume ",
        "put on ",
        "start ",
        "continue ",
    )

    fun parse(raw: String): VoiceIntent {
        val cleaned = raw
            .trim()
            .trimEnd('.', '?', '!', ',')
            .replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) {
            return VoiceIntent(searchQuery = "", autoPlayTopMatch = false, rawQuery = raw)
        }
        val lower = cleaned.lowercase()
        val matchedPrefix = PLAY_PREFIXES.firstOrNull { lower.startsWith(it) }
        return if (matchedPrefix != null) {
            val stripped = cleaned.substring(matchedPrefix.length).trim()
            if (stripped.isNotEmpty()) {
                VoiceIntent(
                    searchQuery = stripped,
                    autoPlayTopMatch = true,
                    rawQuery = cleaned,
                )
            } else {
                VoiceIntent(searchQuery = cleaned, autoPlayTopMatch = false, rawQuery = cleaned)
            }
        } else {
            VoiceIntent(searchQuery = cleaned, autoPlayTopMatch = false, rawQuery = cleaned)
        }
    }

    fun pickBestMatch(query: String, results: SearchResults): MediaItem? {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return null
        val candidates = results.movies + results.episodes + results.series
        if (candidates.isEmpty()) return null

        return candidates.firstOrNull { it.title.trim().lowercase() == normalized }
            ?: candidates.firstOrNull {
                !it.seriesName.isNullOrBlank() && it.seriesName.trim().lowercase() == normalized
            }
            ?: candidates.firstOrNull { it.title.trim().lowercase().startsWith(normalized) }
            ?: candidates.firstOrNull()
    }
}
