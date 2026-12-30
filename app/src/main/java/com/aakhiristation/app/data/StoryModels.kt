package com.aakhiristation.app.data

data class CharacterInfo(
    val id: String,
    val displayName: String,
    val label: String,
    val role: String,
    val colorHex: String,
)

data class DialoguePreview(
    val characterId: String,
    val text: String,
)

data class Episode(
    val id: String,
    val partNumber: Int,
    val title: String,
    val summary: String,
    val assetPath: String,
    val durationMs: Long,
    val characterIds: List<String>,
    val waveform: List<Float>,
    val previewLines: List<DialoguePreview>,
)

data class StorySeries(
    val seriesId: String,
    val title: String,
    val hindiTitle: String,
    val genre: String,
    val language: String,
    val rating: Double,
    val listeners: String,
    val tags: List<String>,
    val description: String,
    val totalDurationMs: Long,
    val characters: Map<String, CharacterInfo>,
    val episodes: List<Episode>,
)

data class EpisodeProgress(
    val episodeId: String,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val lastPlayedAt: Long,
) {
    val fraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

fun formatShortTotal(ms: Long): String {
    val totalMinutes = (ms / 60000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${mins}m" else "${totalMinutes}m"
}
