package com.example.media

import androidx.compose.ui.graphics.ColorMatrix
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import com.example.data.model.ColorGradeConfig
import com.example.data.model.VideoClip
import kotlin.math.abs

@UnstableApi
object ColorFilterEffectFactory {

    /**
     * Generates real-time Compose ColorMatrix for 60fps zero-latency preview scrubbing.
     */
    fun toComposeColorMatrix(grade: ColorGradeConfig): ColorMatrix {
        val result = ColorMatrix()

        // Saturation
        val satMatrix = ColorMatrix().apply {
            setToSaturation((1f + grade.saturation).coerceIn(0f, 2f))
        }
        result.timesAssign(satMatrix)

        // Contrast + Brightness + Warmth/Cool Temperature
        val contrastScale = (1f + grade.contrast * 1.4f).coerceIn(0.3f, 2.2f)
        val translate = (grade.brightness * 120f) + (1f - contrastScale) * 128f
        val rShift = grade.temperature * 0.28f
        val bShift = -grade.temperature * 0.28f

        val adjustMatrix = ColorMatrix(
            floatArrayOf(
                contrastScale * (1f + rShift), 0f, 0f, 0f, translate,
                0f, contrastScale, 0f, 0f, translate,
                0f, 0f, contrastScale * (1f + bShift), 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.timesAssign(adjustMatrix)
        return result
    }

    /**
     * Generates hardware-accelerated OpenGL Media3 Effects for Transformer export & CompositionPlayer.
     */
    fun buildMedia3VideoEffects(
        clip: VideoClip,
        masterGrade: ColorGradeConfig
    ): List<Effect> {
        val effects = mutableListOf<Effect>()
        val grade = mergeGrades(clip.colorGrade, masterGrade)

        if (abs(clip.rotationDegrees) > 0.1f) {
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(clip.rotationDegrees)
                    .build()
            )
        }

        if (abs(grade.brightness) > 0.01f) {
            effects.add(Brightness(grade.brightness.coerceIn(-0.9f, 0.9f)))
        }

        if (abs(grade.contrast) > 0.01f) {
            effects.add(Contrast(grade.contrast.coerceIn(-0.9f, 0.9f)))
        }

        if (abs(grade.saturation) > 0.01f) {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation((grade.saturation * 100f).coerceIn(-100f, 100f))
                    .build()
            )
        }

        if (abs(grade.temperature) > 0.01f) {
            val redScale = (1f + grade.temperature * 0.35f).coerceIn(0.5f, 1.5f)
            val blueScale = (1f - grade.temperature * 0.35f).coerceIn(0.5f, 1.5f)
            effects.add(
                RgbAdjustment.Builder()
                    .setRedScale(redScale)
                    .setGreenScale(1.0f)
                    .setBlueScale(blueScale)
                    .build()
            )
        }

        return effects
    }

    fun mergeGrades(clipGrade: ColorGradeConfig, masterGrade: ColorGradeConfig): ColorGradeConfig {
        if (masterGrade.isDefault) return clipGrade
        if (clipGrade.isDefault) return masterGrade
        return ColorGradeConfig(
            presetId = clipGrade.presetId,
            brightness = (clipGrade.brightness + masterGrade.brightness).coerceIn(-0.6f, 0.6f),
            contrast = (clipGrade.contrast + masterGrade.contrast).coerceIn(-0.6f, 0.6f),
            saturation = (clipGrade.saturation + masterGrade.saturation).coerceIn(-1f, 1f),
            temperature = (clipGrade.temperature + masterGrade.temperature).coerceIn(-0.6f, 0.6f),
            vignette = maxOf(clipGrade.vignette, masterGrade.vignette),
            sharpen = maxOf(clipGrade.sharpen, masterGrade.sharpen)
        )
    }
}
