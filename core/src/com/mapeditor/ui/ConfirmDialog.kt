package com.mapeditor.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle
import com.badlogic.gdx.utils.Align
import com.mapeditor.ui.themes.EditorFontManager

class ConfirmDialog(
    title: String,
    message: String,
    style: WindowStyle,
    confirmText: String = UiStrings.Confirm,
    cancelText: String = UiStrings.Cancel,
    private val onConfirmed: () -> Unit
) : Dialog(title, style) {

    init {
        val contentLabel = Label(
            message,
            Label.LabelStyle(EditorFontManager.get(22, EditorFontManager.Role.Body, "font.ttf"), Color.WHITE)
        ).apply {
            setWrap(true)
            setAlignment(Align.left)
        }

        contentTable.pad(16f)
        contentTable.add(contentLabel).width(680f).left().row()

        button(cancelText, false)
        button(confirmText, true)
    }

    override fun result(`object`: Any?) {
        if (`object` == true) {
            onConfirmed.invoke()
        }
    }
}

