package com.example.data.model

data class ColorPresetItem(
    val id: String,
    val arabicName: String,
    val badgeColorHex: Long,
    val config: ColorGradeConfig
)

object ColorPresets {
    val all: List<ColorPresetItem> = listOf(
        ColorPresetItem(
            id = "none",
            arabicName = "أصلي",
            badgeColorHex = 0xFF6B7792,
            config = ColorGradeConfig(presetId = "none")
        ),
        ColorPresetItem(
            id = "teal_orange",
            arabicName = "سينما برتقالي",
            badgeColorHex = 0xFF00BCD4,
            config = ColorGradeConfig(
                presetId = "teal_orange",
                brightness = 0.02f,
                contrast = 0.18f,
                saturation = 0.14f,
                temperature = 0.16f,
                vignette = 0.25f,
                sharpen = 0.2f
            )
        ),
        ColorPresetItem(
            id = "noir_bw",
            arabicName = "نوار كلاسيك",
            badgeColorHex = 0xFF9E9E9E,
            config = ColorGradeConfig(
                presetId = "noir_bw",
                brightness = -0.02f,
                contrast = 0.28f,
                saturation = -1.0f,
                temperature = 0f,
                vignette = 0.4f,
                sharpen = 0.3f
            )
        ),
        ColorPresetItem(
            id = "golden_hour",
            arabicName = "ساعة ذهبية",
            badgeColorHex = 0xFFFFB020,
            config = ColorGradeConfig(
                presetId = "golden_hour",
                brightness = 0.06f,
                contrast = 0.1f,
                saturation = 0.22f,
                temperature = 0.28f,
                vignette = 0.15f,
                sharpen = 0.1f
            )
        ),
        ColorPresetItem(
            id = "cyber_neon",
            arabicName = "سايبر نيون",
            badgeColorHex = 0xFFFF3B7F,
            config = ColorGradeConfig(
                presetId = "cyber_neon",
                brightness = 0.03f,
                contrast = 0.25f,
                saturation = 0.42f,
                temperature = -0.22f,
                vignette = 0.3f,
                sharpen = 0.35f
            )
        ),
        ColorPresetItem(
            id = "vintage_film",
            arabicName = "فيلم قديم",
            badgeColorHex = 0xFFD4A373,
            config = ColorGradeConfig(
                presetId = "vintage_film",
                brightness = 0.04f,
                contrast = -0.08f,
                saturation = -0.25f,
                temperature = 0.20f,
                vignette = 0.38f,
                sharpen = 0f
            )
        ),
        ColorPresetItem(
            id = "crisp_hdr",
            arabicName = "وضوح HDR",
            badgeColorHex = 0xFF10B981,
            config = ColorGradeConfig(
                presetId = "crisp_hdr",
                brightness = 0.04f,
                contrast = 0.22f,
                saturation = 0.25f,
                temperature = -0.04f,
                vignette = 0.05f,
                sharpen = 0.55f
            )
        ),
        ColorPresetItem(
            id = "matte_cinema",
            arabicName = "مطفي فاخر",
            badgeColorHex = 0xFF8B5CF6,
            config = ColorGradeConfig(
                presetId = "matte_cinema",
                brightness = 0.03f,
                contrast = -0.14f,
                saturation = -0.12f,
                temperature = -0.08f,
                vignette = 0.2f,
                sharpen = 0.15f
            )
        )
    )

    fun findById(id: String): ColorPresetItem =
        all.firstOrNull { it.id == id } ?: all.first()
}
