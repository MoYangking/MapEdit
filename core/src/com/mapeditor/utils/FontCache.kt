package com.mapeditor.utils

import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.mapeditor.ui.themes.EditorFontManager

object FontCache {
    @Deprecated("Use EditorFontManager.get(fontSize, role) (incremental fonts, no per-text caching).")
    fun getFont(fontFilePath: String, fontSize: Int, characters: String): BitmapFont {
        return EditorFontManager.get(fontSize, EditorFontManager.Role.Body, fontFilePath)
    }
}
