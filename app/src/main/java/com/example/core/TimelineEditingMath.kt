package com.example.core

/**
 * Pure timeline hit-testing helpers shared by the editor and unit tests.
 */
object TimelineEditingMath {
    fun findClipIndexAtPosition(durationsMs: List<Long>, positionMs: Long): Int {
        if (positionMs < 0L || durationsMs.isEmpty()) return -1
        var cursor = 0L
        durationsMs.forEachIndexed { index, rawDuration ->
            val end = cursor + rawDuration.coerceAtLeast(0L)
            if (positionMs >= cursor && (positionMs < end || (index == durationsMs.lastIndex && positionMs == end))) {
                return index
            }
            cursor = end
        }
        return -1
    }

    fun findDropTargetIndex(widthsPx: List<Float>, fromIndex: Int, dragDeltaPx: Float): Int {
        if (fromIndex !in widthsPx.indices || !dragDeltaPx.isFinite()) return -1
        var cursor = 0f
        val centers = widthsPx.map { width ->
            val safeWidth = width.coerceAtLeast(1f)
            (cursor + safeWidth / 2f).also { cursor += safeWidth }
        }
        val draggedCenter = centers[fromIndex] + dragDeltaPx
        return centers.indexOfFirst { draggedCenter <= it }.let { target ->
            if (target == -1) centers.lastIndex else target
        }
    }
}
