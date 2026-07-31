package com.mapeditor.ui.themes

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable
import com.mapeditor.utils.TextureManager
import kotlin.math.min

object EditorStyles {
    val background: Texture = TextureManager["icon/background.png"]

    val upDrawable: NinePatchDrawable = createNinePatchDrawable(EditorColors.BUTTON_UP)
    val downDrawable: NinePatchDrawable = createNinePatchDrawable(EditorColors.BUTTON_DOWN)
    val selectedDrawable: NinePatchDrawable = createNinePatchDrawable(EditorColors.BUTTON_SELECTED)
    val disabledDrawable: NinePatchDrawable = createNinePatchDrawable(EditorColors.BUTTON_DISABLED)
    val hoverDrawable: NinePatchDrawable = createNinePatchDrawable(EditorColors.BUTTON_HOVER)
    val focusDrawable: NinePatchDrawable = createNinePatchDrawable(EditorColors.BUTTON_FOCUS)
    val darkBackground: NinePatchDrawable = createNinePatchDrawable(EditorColors.BACKGROUND_DARK)

    // 默认标签样式
    val defaultLabel = Label.LabelStyle(BitmapFont(), Color.WHITE)

    val BUTTON_SMALL_WiDTH: Float
        get() = EditorMetrics.buttonSmallWidth
    val BUTTON_SMALL_HEIGHT: Float
        get() = EditorMetrics.buttonSmallHeight

    val BUTTON_MEDIUM_WiDTH: Float
        get() = EditorMetrics.buttonMediumWidth
    val BUTTON_MEDIUM_HEIGHT: Float
        get() = EditorMetrics.buttonMediumHeight

    fun calculateButtonSize(landscapeWidth: Float, landscapeHeight: Float, portraitSize: Float): Pair<Float, Float> {
        // Back-compat helper (avoid calling Gdx.app.log here).
        val screenWidth = Gdx.graphics.width
        val screenHeight = Gdx.graphics.height

        return if (screenWidth > screenHeight) {
            screenWidth * landscapeWidth to screenHeight * landscapeHeight
        } else {
            val size = min(screenWidth, screenHeight) * portraitSize
            size to size
        }
    }


    private fun createNinePatchDrawable(color: Color): NinePatchDrawable {
        // 统一 NinePatch split，避免不同组件使用不同边界导致的小尺寸渲染瑕疵。
        val split = EditorMetrics.ninePatchSplit
        val ninePatch = NinePatch(background, split, split, split, split).apply {
            setColor(color)
        }
        return NinePatchDrawable(ninePatch)
    }
}
