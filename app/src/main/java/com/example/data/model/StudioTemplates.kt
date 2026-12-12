package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

data class StudioTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val aspectRatio: AspectRatioPreset,
    val colorPresetId: String,
    val defaultHeadline: String,
    val defaultSubtitle: String,
    val badgeLabel: String,
    @DrawableRes val previewResId: Int
)

object StudioTemplates {
    val all: List<StudioTemplate> = listOf(
        StudioTemplate(
            id = "cinema_travel",
            title = "رحلة سينمائية",
            subtitle = "تدرج ألوان دافئ + عناوين عريضة",
            category = "Premiere LUT",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            colorPresetId = "teal_orange",
            defaultHeadline = "رحلة إلى الأعالي",
            defaultSubtitle = "توثيق سينمائي بدقة 4K",
            badgeLabel = "4K HDR",
            previewResId = R.drawable.img_template_cinema_1797075378890
        ),
        StudioTemplate(
            id = "creator_reel",
            title = "ريلز إبداعي سريع",
            subtitle = "مقاس عمودي 9:16 + إيقاع نيون",
            category = "CapCut Cut",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            colorPresetId = "cyber_neon",
            defaultHeadline = "لحظات لا تُنسى",
            defaultSubtitle = "شاهد القصة كاملة",
            badgeLabel = "REELS 9:16",
            previewResId = R.drawable.img_template_social_1797075378695
        ),
        StudioTemplate(
            id = "canva_promo",
            title = "إعلان منتج عصري",
            subtitle = "تصميم مربع + شارة عرض جرافيك",
            category = "Canva Design",
            aspectRatio = AspectRatioPreset.SQUARE_1_1,
            colorPresetId = "crisp_hdr",
            defaultHeadline = "إصدار حصري جديد",
            defaultSubtitle = "جودة استوديو احترافية",
            badgeLabel = "NEW",
            previewResId = R.drawable.img_studio_hero_1797075377677
        ),
        StudioTemplate(
            id = "anamorphic_doc",
            title = "فيلم وثائقي 21:9",
            subtitle = "ألوان نوار مطفية + ترجمة سينمائية",
            category = "Cinema Pro",
            aspectRatio = AspectRatioPreset.CINEMA_21_9,
            colorPresetId = "matte_cinema",
            defaultHeadline = "ما وراء الكواليس",
            defaultSubtitle = "إنتاج استوديو ASYA",
            badgeLabel = "21:9",
            previewResId = R.drawable.img_template_cinema_1797075378890
        )
    )
}
