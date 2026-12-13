package com.example

import com.example.core.TimecodeFormatter
import com.example.data.model.ColorPresets
import com.example.data.model.StudioTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleCatalogTest {

    @Test
    fun `studio catalog and timecode helpers are configured`() {
        assertTrue(ColorPresets.all.size >= 8)
        assertTrue(StudioTemplates.all.size >= 4)
        assertEquals("01:05.50", TimecodeFormatter.formatMs(65_500L))
    }
}
