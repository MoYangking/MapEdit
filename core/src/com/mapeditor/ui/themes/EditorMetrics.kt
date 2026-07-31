package com.mapeditor.ui.themes

import com.badlogic.gdx.Gdx
import kotlin.math.min

/**
 * Centralized UI sizing metrics (no Skin).
 *
 * Call [update] on initial show and on every resize.
 */
object EditorMetrics {
    var screenWidth: Int = 0
        private set
    var screenHeight: Int = 0
        private set
    var density: Float = 1f
        private set

    var padding: Float = 10f
        private set
    var spacing: Float = 10f
        private set

    /**
     * NinePatch split（以源纹理像素为单位），用于统一按钮/面板等的圆角/边界拉伸规则。
     */
    var ninePatchSplit: Int = 20
        private set

    var buttonSmallWidth: Float = 120f
        private set
    var buttonSmallHeight: Float = 80f
        private set
    var buttonMediumWidth: Float = 160f
        private set
    var buttonMediumHeight: Float = 100f
        private set

    var listItemHeight: Float = 110f
        private set

    fun update(
        width: Int = Gdx.graphics.width,
        height: Int = Gdx.graphics.height,
        density: Float = try {
            Gdx.graphics.density
        } catch (_: Exception) {
            1f
        }
    ) {
        screenWidth = width
        screenHeight = height
        this.density = density.coerceIn(0.75f, 4f)

        val basePadding = 10f * this.density
        padding = basePadding.coerceIn(8f, 18f)
        spacing = padding

        // Split 基于源纹理像素，不随 DPI 线性缩放；统一入口便于后续按需调整。
        ninePatchSplit = 20

        val (smallW, smallH) = calculateButtonSize(0.08f, 0.10f, 0.14f)
        buttonSmallWidth = smallW
        buttonSmallHeight = smallH

        val (mediumW, mediumH) = calculateButtonSize(0.10f, 0.12f, 0.17f)
        buttonMediumWidth = mediumW
        buttonMediumHeight = mediumH

        listItemHeight = (110f * this.density).coerceIn(84f, 160f)
    }

    private fun calculateButtonSize(
        landscapeWidth: Float,
        landscapeHeight: Float,
        portraitSize: Float
    ): Pair<Float, Float> {
        val w = screenWidth.takeIf { it > 0 } ?: Gdx.graphics.width
        val h = screenHeight.takeIf { it > 0 } ?: Gdx.graphics.height

        return if (w > h) {
            w * landscapeWidth to h * landscapeHeight
        } else {
            val size = min(w, h) * portraitSize
            size to size
        }
    }
}
