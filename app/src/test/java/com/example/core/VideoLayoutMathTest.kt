package com.example.core

import com.example.data.model.VideoCompositionLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoLayoutMathTest {
    @Test
    fun sideBySidePlacesTwoVideoInputsInSeparateHorizontalCells() {
        val left = VideoLayoutMath.cell(VideoCompositionLayout.SIDE_BY_SIDE, 0, 2)
        val right = VideoLayoutMath.cell(VideoCompositionLayout.SIDE_BY_SIDE, 1, 2)
        assertEquals(0.25f, left.xNormalized, 0.0001f)
        assertEquals(0.75f, right.xNormalized, 0.0001f)
        assertEquals(0.5f, left.yNormalized, 0.0001f)
        assertEquals(left.scale, right.scale, 0.0001f)
    }

    @Test
    fun gridCentersIncompleteLastRow() {
        val third = VideoLayoutMath.cell(VideoCompositionLayout.GRID, 2, 3)
        assertEquals(0.5f, third.xNormalized, 0.0001f)
        assertEquals(0.75f, third.yNormalized, 0.0001f)
    }

    @Test
    fun freeLayoutKeepsFullFrame() {
        val cell = VideoLayoutMath.cell(VideoCompositionLayout.FREE, 1, 3)
        assertEquals(0.5f, cell.xNormalized, 0.0001f)
        assertEquals(0.5f, cell.yNormalized, 0.0001f)
        assertEquals(1f, cell.scale, 0.0001f)
    }
}
