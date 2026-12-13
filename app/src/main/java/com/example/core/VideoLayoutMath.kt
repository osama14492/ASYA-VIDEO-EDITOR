package com.example.core

import com.example.data.model.VideoCompositionLayout
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

data class VideoLayoutCell(
    val xNormalized: Float,
    val yNormalized: Float,
    val scale: Float
)

object VideoLayoutMath {
    fun cell(layout: VideoCompositionLayout, inputIndex: Int, totalInputs: Int): VideoLayoutCell {
        if (layout == VideoCompositionLayout.FREE) return VideoLayoutCell(0.5f, 0.5f, 1f)
        val count = totalInputs.coerceAtLeast(1)
        val columns = when (layout) {
            VideoCompositionLayout.SIDE_BY_SIDE -> count
            VideoCompositionLayout.GRID -> ceil(sqrt(count.toDouble())).toInt().coerceAtLeast(1)
            VideoCompositionLayout.FREE -> 1
        }
        val rows = ceil(count.toFloat() / columns).toInt().coerceAtLeast(1)
        val safeIndex = inputIndex.coerceIn(0, count - 1)
        val row = safeIndex / columns
        val column = safeIndex % columns
        val itemsInRow = (count - row * columns).coerceAtMost(columns).coerceAtLeast(1)
        val x = (column + 0.5f) / itemsInRow.toFloat()
        val y = (row + 0.5f) / rows.toFloat()
        val scale = (0.92f / max(columns, rows)).coerceIn(0.12f, 0.92f)
        return VideoLayoutCell(x, y, scale)
    }
}
