package com.example.core

import com.example.data.model.OverlayClip
import com.example.data.model.OverlayKeyframe

data class OverlayTransform(val xNormalized: Float, val yNormalized: Float, val scale: Float, val opacity: Float)

object OverlayKeyframeMath {
    fun evaluate(overlay: OverlayClip, elapsedMs: Long): OverlayTransform {
        val frames = overlay.keyframes.sortedBy { it.timeMs }
        if (frames.isEmpty()) return OverlayTransform(overlay.xNormalized, overlay.yNormalized, overlay.scale, overlay.opacity)
        val time = elapsedMs.coerceIn(0L, overlay.durationMs.coerceAtLeast(0L))
        val before = frames.lastOrNull { it.timeMs <= time }
        val after = frames.firstOrNull { it.timeMs >= time }
        if (before == null) return after!!.toTransform()
        if (after == null) return before.toTransform()
        if (before.timeMs == after.timeMs) return before.toTransform()
        val fraction = ((time - before.timeMs).toFloat() / (after.timeMs - before.timeMs).toFloat()).coerceIn(0f, 1f)
        return OverlayTransform(
            lerp(before.xNormalized, after.xNormalized, fraction).coerceIn(0f, 1f),
            lerp(before.yNormalized, after.yNormalized, fraction).coerceIn(0f, 1f),
            lerp(before.scale, after.scale, fraction).coerceIn(0.05f, 2f),
            lerp(before.opacity, after.opacity, fraction).coerceIn(0f, 1f)
        )
    }
    private fun OverlayKeyframe.toTransform() = OverlayTransform(xNormalized.coerceIn(0f, 1f), yNormalized.coerceIn(0f, 1f), scale.coerceIn(0.05f, 2f), opacity.coerceIn(0f, 1f))
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}