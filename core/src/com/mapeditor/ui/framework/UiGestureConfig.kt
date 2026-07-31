package com.mapeditor.ui.framework

import com.mapeditor.ui.themes.EditorMetrics

object UiGestureConfig {
    /**
     * Long-press duration for drag/reorder interactions.
     */
    val longPressSeconds: Float = 0.45f

    /**
     * Tap square size used by gesture/click detection (scaled by density).
     */
    val tapSquareSize: Float
        get() = 20f * EditorMetrics.density.coerceIn(1f, 3f)
}

