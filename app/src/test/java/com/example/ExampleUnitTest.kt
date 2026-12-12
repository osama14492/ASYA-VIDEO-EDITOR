package com.example

import com.example.core.TimecodeFormatter
import com.example.data.model.ClipMediaType
import com.example.data.model.ColorGradeConfig
import com.example.data.model.ColorPresets
import com.example.data.model.ProjectTimelineData
import com.example.data.model.StudioTemplates
import com.example.data.model.VideoClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `timecode formatting is accurate`() {
        assertEquals("00:00.00", TimecodeFormatter.formatMs(0L))
        assertEquals("01:05.50", TimecodeFormatter.formatMs(65_500L))
        assertEquals("02:10", TimecodeFormatter.formatShort(130_000L))
    }

    @Test
    fun `clip trim and speed compute effective duration`() {
        val clip = VideoClip(
            uriString = "file:///tmp/sample.mp4",
            title = "Test",
            mediaType = ClipMediaType.VIDEO,
            sourceDurationMs = 10_000L,
            trimStartMs = 2_000L,
            trimEndMs = 8_000L,
            speed = 2.0f
        )
        assertEquals(6_000L, clip.trimmedSourceMs)
        assertEquals(3_000L, clip.effectiveDurationMs)

        val timeline = ProjectTimelineData(mainClips = listOf(clip))
        assertEquals(3_000L, timeline.totalMainDurationMs)
        assertEquals(3_000L, timeline.totalTimelineDurationMs)
    }

    @Test
    fun `color presets and templates are populated`() {
        assertTrue(ColorPresets.all.size >= 8)
        assertFalse(ColorPresets.findById("teal_orange").config.isDefault)
        assertTrue(ColorGradeConfig().isDefault)
        assertTrue(StudioTemplates.all.size >= 4)
    }
}
