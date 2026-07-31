package com.mapeditor.ui.themes

import com.badlogic.gdx.Gdx

/**
 * Single entrypoint to refresh UI theme sizing (no Skin).
 */
object EditorTheme {
    fun update(width: Int = Gdx.graphics.width, height: Int = Gdx.graphics.height) {
        EditorMetrics.update(width, height)
    }
}

