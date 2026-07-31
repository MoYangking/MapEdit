package com.mapeditor.ui

import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle
import com.badlogic.gdx.utils.Align
import com.mapeditor.ui.themes.EditorFontManager

class SimpleMessageDialog(
    title: String,
    message: String,
    style: WindowStyle,
    closeText: String = UiStrings.Confirm
) : Dialog(title, style) {

    init {
        val contentLabel = Label(
            message,
            Label.LabelStyle(EditorFontManager.get(22, EditorFontManager.Role.Body, "font.ttf"), com.badlogic.gdx.graphics.Color.WHITE)
        ).apply {
            setAlignment(Align.left)
            setWrap(true)
        }

        contentTable.pad(16f)
        contentTable.add(contentLabel).width(640f).left().row()

        button(closeText, true)
    }
}

