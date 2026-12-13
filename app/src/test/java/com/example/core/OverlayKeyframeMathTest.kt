package com.example.core

import com.example.data.model.OverlayClip
import com.example.data.model.OverlayKeyframe
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayKeyframeMathTest {
    @Test fun interpolatesAllTransformProperties() {
        val clip = OverlayClip(uriString = "file:///pip.png", title = "pip", durationMs = 4000L, keyframes = listOf(
            OverlayKeyframe(0L, 0.2f, 0.3f, 0.2f, 0.4f),
            OverlayKeyframe(4000L, 0.8f, 0.7f, 0.6f, 1f)
        ))
        val result = OverlayKeyframeMath.evaluate(clip, 2000L)
        assertEquals(0.5f, result.xNormalized, 0.0001f)
        assertEquals(0.5f, result.yNormalized, 0.0001f)
        assertEquals(0.4f, result.scale, 0.0001f)
        assertEquals(0.7f, result.opacity, 0.0001f)
    }

    @Test fun clampsOutsideKeyframeRange() {
        val clip = OverlayClip(uriString = "file:///pip.png", title = "pip", durationMs = 4000L, keyframes = listOf(
            OverlayKeyframe(1000L, 0.25f, 0.25f, 0.25f, 0.25f),
            OverlayKeyframe(3000L, 0.75f, 0.75f, 0.75f, 0.75f)
        ))
        assertEquals(0.25f, OverlayKeyframeMath.evaluate(clip, 0L).xNormalized, 0.0001f)
        assertEquals(0.75f, OverlayKeyframeMath.evaluate(clip, 4000L).opacity, 0.0001f)
    }
}