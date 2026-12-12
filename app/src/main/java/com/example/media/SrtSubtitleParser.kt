package com.example.media

import com.example.ai.AiCaptionLine
import com.example.data.model.TextStylePreset

/**
 * Parses SubRip (.srt) subtitles into timeline caption cues.
 * Supports comma or dot milliseconds, optional cue indices, and multiline text.
 */
object SrtSubtitleParser {
    private val timestamp = Regex(
        """(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})"""
    )

    fun parse(content: String): List<AiCaptionLine> {
        val normalized = content.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val blocks = normalized.trim().split(Regex("""\n\s*\n+"""))
        val cues = blocks.mapNotNull { block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeIndex = lines.indexOfFirst { timestamp.containsMatchIn(it) }
            if (timeIndex < 0) return@mapNotNull null
            val match = timestamp.find(lines[timeIndex]) ?: return@mapNotNull null
            val values = (1..8).map { match.groupValues[it].toLong() }
            fun toMs(offset: Int): Long =
                (((values[offset] * 60 + values[offset + 1]) * 60 + values[offset + 2]) * 1000) + values[offset + 3]
            val start = toMs(0)
            val end = toMs(4)
            val text = lines.drop(timeIndex + 1).joinToString("\n").trim()
            if (text.isBlank() || end <= start) return@mapNotNull null
            AiCaptionLine(
                text = text,
                startMs = start,
                endMs = end,
                styleId = TextStylePreset.CINEMA_SUBTITLE.id
            )
        }
        return cues.sortedBy { it.startMs }
    }
}
