package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.TimecodeFormatter
import com.example.data.model.ColorPresets
import com.example.data.model.StudioTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and studio catalog are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ASYA Video Editor Pro", appName)
        assertTrue(ColorPresets.all.size >= 8)
        assertTrue(StudioTemplates.all.size >= 4)
        assertEquals("01:05.50", TimecodeFormatter.formatMs(65_500L))
    }
}
