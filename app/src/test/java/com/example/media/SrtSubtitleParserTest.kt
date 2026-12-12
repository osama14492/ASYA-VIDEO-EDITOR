package com.example.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SrtSubtitleParserTest {

    @Test
    fun parsesCommaAndDotMillisecondsAndSortsCues() {
        val source = """
            2
            00:00:02,500 --> 00:00:03,750
            السطر الثاني

            1
            00:00:00.100 --> 00:00:01.200
            السطر الأول
        """.trimIndent()

        val result = SrtSubtitleParser.parse(source)

        assertEquals(2, result.size)
        assertEquals("السطر الأول", result[0].text)
        assertEquals(100L, result[0].startMs)
        assertEquals(1_200L, result[0].endMs)
        assertEquals("السطر الثاني", result[1].text)
        assertEquals(2_500L, result[1].startMs)
        assertEquals(3_750L, result[1].endMs)
    }

    @Test
    fun preservesMultilineCaptionText() {
        val source = """
            1
            00:00:01,000 --> 00:00:04,000
            أهلاً بك
            في استوديو آسيا
        """.trimIndent()

        val result = SrtSubtitleParser.parse(source)

        assertEquals(1, result.size)
        assertEquals("أهلاً بك\nفي استوديو آسيا", result.single().text)
    }

    @Test
    fun ignoresMalformedAndEmptyCues() {
        val source = """
            1
            timestamp missing
            no caption

            2
            00:00:03,000 --> 00:00:02,000
            وقت غير صالح

            3
            00:00:04,000 --> 00:00:05,000
        """.trimIndent()

        val result = SrtSubtitleParser.parse(source)

        assertTrue(result.isEmpty())
    }
}
