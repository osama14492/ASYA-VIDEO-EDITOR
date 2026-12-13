package com.example.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AspectRatioPreset(
    val label: String,
    val arabicTag: String,
    val ratioValue: Float,
    val exportWidth: Int,
    val exportHeight: Int
) {
    PORTRAIT_9_16("9:16", "ريلز / تيك توك", 9f / 16f, 1080, 1920),
    LANDSCAPE_16_9("16:9", "يوتيوب / سينما", 16f / 9f, 1920, 1080),
    SQUARE_1_1("1:1", "إنستغرام", 1f, 1080, 1080),
    CINEMA_21_9("21:9", "شاشة عريضة", 21f / 9f, 1920, 822)
}

@Serializable
enum class ClipMediaType {
    VIDEO,
    IMAGE
}

@Serializable
enum class VideoCompositionLayout {
    FREE,
    SIDE_BY_SIDE,
    GRID
}

@Serializable
enum class TransitionType(val arabicName: String) {
    NONE("بدون"),
    CROSS_FADE("تلاشي ناعم"),
    SLIDE_LEFT("انزلاق"),
    ZOOM_IN("تقريب"),
    FLASH_WHITE("وميض")
}

@Serializable
data class ColorGradeConfig(
    val presetId: String = "none",
    val brightness: Float = 0f,     // -0.5f .. 0.5f
    val contrast: Float = 0f,       // -0.5f .. 0.5f
    val saturation: Float = 0f,     // -1.0f .. 1.0f
    val temperature: Float = 0f,    // -0.5f .. 0.5f (cool to warm)
    val vignette: Float = 0f,       // 0f .. 1.0f
    val sharpen: Float = 0f         // 0f .. 1.0f
) {
    val isDefault: Boolean
        get() = presetId == "none" &&
            brightness == 0f &&
            contrast == 0f &&
            saturation == 0f &&
            temperature == 0f &&
            vignette == 0f &&
            sharpen == 0f
}

@Serializable
data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val title: String,
    val mediaType: ClipMediaType = ClipMediaType.VIDEO,
    val sourceDurationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val isMuted: Boolean = false,
    val transitionOut: TransitionType = TransitionType.NONE,
    val colorGrade: ColorGradeConfig = ColorGradeConfig(),
    val thumbnailPaths: List<String> = emptyList()
) {
    val trimmedSourceMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(300L)

    val effectiveDurationMs: Long
        get() = (trimmedSourceMs / speed.coerceIn(0.25f, 4.0f)).toLong().coerceAtLeast(300L)
}

@Serializable
data class OverlayKeyframe(val timeMs: Long, val xNormalized: Float, val yNormalized: Float, val scale: Float, val opacity: Float)

@Serializable
data class OverlayClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val title: String,
    val mediaType: ClipMediaType = ClipMediaType.IMAGE,
    val startMs: Long = 0L,
    val durationMs: Long = 3500L,
    val xNormalized: Float = 0.72f,
    val yNormalized: Float = 0.24f,
    val scale: Float = 0.34f,
    val opacity: Float = 1.0f,
    val colorGrade: ColorGradeConfig = ColorGradeConfig(),
    val keyframes: List<OverlayKeyframe> = emptyList()
) {
    val endMs: Long get() = startMs + durationMs
}

@Serializable
data class AudioTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val title: String,
    val startOffsetMs: Long = 0L,
    val sourceDurationMs: Long = 15000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val volume: Float = 0.85f,
    val fadeInMs: Long = 400L,
    val fadeOutMs: Long = 600L,
    val isMuted: Boolean = false
) {
    val effectiveDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(500L)

    val endOffsetMs: Long
        get() = startOffsetMs + effectiveDurationMs
}

@Serializable
enum class TextStylePreset(
    val id: String,
    val arabicName: String,
    val defaultTextColor: Long,
    val defaultBgColor: Long
) {
    MINIMAL("minimal", "عنوان ناعم", 0xFFF3F6FC, 0x00000000),
    NEON_GLOW("neon_glow", "نيون ساطع", 0xFF00E5FF, 0xAA090B10),
    CINEMA_SUBTITLE("cinema_subtitle", "ترجمة سينما", 0xFFFFFFFF, 0xCC000000),
    BOLD_BADGE("bold_badge", "شارة كانفا", 0xFF090B10, 0xFFFFB020),
    CORAL_HIGHLIGHT("coral_highlight", "تركيز حيوي", 0xFFFFFFFF, 0xDDFF3B7F)
}

@Serializable
data class TextOverlayClip(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val styleId: String = TextStylePreset.NEON_GLOW.id,
    val startMs: Long = 0L,
    val endMs: Long = 4000L,
    val xNormalized: Float = 0.5f,
    val yNormalized: Float = 0.78f,
    val fontSizeSp: Float = 22f,
    val colorHex: Long = 0xFF00E5FF,
    val backgroundHex: Long = 0xAA090B10
)

@Serializable
data class StickerOverlayClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val iconKey: String,
    val startMs: Long = 0L,
    val endMs: Long = 4000L,
    val xNormalized: Float = 0.22f,
    val yNormalized: Float = 0.16f,
    val scale: Float = 1.0f
)

@Serializable
data class ProjectTimelineData(
    val mainClips: List<VideoClip> = emptyList(),
    val overlayClips: List<OverlayClip> = emptyList(),
    val audioClips: List<AudioTrackClip> = emptyList(),
    val textOverlays: List<TextOverlayClip> = emptyList(),
    val stickerOverlays: List<StickerOverlayClip> = emptyList(),
    val masterColorGrade: ColorGradeConfig = ColorGradeConfig(),
    val videoCompositionLayout: VideoCompositionLayout = VideoCompositionLayout.FREE
) {
    val totalMainDurationMs: Long
        get() = mainClips.sumOf { it.effectiveDurationMs }

    val totalTimelineDurationMs: Long
        get() = maxOf(
            totalMainDurationMs,
            overlayClips.maxOfOrNull { it.endMs } ?: 0L,
            audioClips.maxOfOrNull { it.endOffsetMs } ?: 0L,
            textOverlays.maxOfOrNull { it.endMs } ?: 0L,
            stickerOverlays.maxOfOrNull { it.endMs } ?: 0L
        )
}

data class ExportSettings(
    val resolutionLabel: String = "1080p",
    val fps: Int = 30,
    val useHevc: Boolean = false
)
