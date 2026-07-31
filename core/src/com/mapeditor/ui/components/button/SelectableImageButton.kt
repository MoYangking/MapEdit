package com.mapeditor.ui.components.button

import com.badlogic.gdx.graphics.Texture
import com.mapeditor.ui.themes.EditorStyles


open class SelectableImageButton(
    labelText: String,
    iconTexture: Texture,
    buttonWidth: Float,
    buttonHeight: Float,
    iconSize: Float
) : BaseImageButton(labelText, iconTexture, buttonWidth, buttonHeight, iconSize) {

    private val selectStyle = ImageButtonStyle().apply {
        up = EditorStyles.selectedDrawable
        down = EditorStyles.selectedDrawable
        over = EditorStyles.focusDrawable
        disabled = EditorStyles.disabledDrawable
    }

    private val unselectStyle = ImageButtonStyle().apply {
        up = EditorStyles.upDrawable
        down = EditorStyles.downDrawable
        over = EditorStyles.hoverDrawable
        disabled = EditorStyles.disabledDrawable
    }

    var isSelect: Boolean = false
        set(value) {
            field = value
            style = if (value) selectStyle else unselectStyle
        }

    override fun resize(width: Float, height: Float) {
        super.resize(width, height)
        style = if (isSelect) selectStyle else unselectStyle
    }
}
