package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineEditingMathTest {
    @Test
    fun exactClipBoundarySelectsFollowingClip() {
        assertEquals(1, TimelineEditingMath.findClipIndexAtPosition(listOf(1000L, 2000L), 1000L))
    }

    @Test
    fun finalTimelinePositionBelongsToLastClip() {
        assertEquals(1, TimelineEditingMath.findClipIndexAtPosition(listOf(1000L, 2000L), 3000L))
    }

    @Test
    fun mixedClipWidthsDetermineDropTargetByCenter() {
        assertEquals(1, TimelineEditingMath.findDropTargetIndex(listOf(100f, 300f, 100f), 0, 200f))
        assertEquals(2, TimelineEditingMath.findDropTargetIndex(listOf(100f, 300f, 100f), 1, 250f))
    }

    @Test
    fun invalidPositionsAndIndexesAreRejected() {
        assertEquals(-1, TimelineEditingMath.findClipIndexAtPosition(listOf(1000L), -1L))
        assertEquals(-1, TimelineEditingMath.findDropTargetIndex(listOf(100f), 2, 20f))
    }
}
