package com.mapeditor.ui.themes

import com.badlogic.gdx.graphics.g2d.BitmapFont

object EditorFonts {
    @Deprecated("Use EditorFontManager.get(fontSize, role) (incremental fonts, no per-text caching).")
    fun getFont(fontFilePath: String, fontSize: Int, characters: String): BitmapFont {
        // Keep the signature for backwards compatibility but ignore the dynamic characters key.
        return EditorFontManager.get(fontSize, EditorFontManager.Role.Body, fontFilePath)
    }
}
