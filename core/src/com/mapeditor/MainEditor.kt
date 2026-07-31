package com.mapeditor

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.utils.TextureManager

class MainEditor : Game() {
    lateinit var editorScreen: EditorScreen
    override fun create() {
        try {
            editorScreen = EditorScreen(this)
            setScreen(editorScreen)
            Gdx.app.log("MainEditor", "屏幕已设置")
        } catch (e: Exception) {
            Gdx.app.error("MainEditor", "设置屏幕时出错", e)
        }
    }



    override fun dispose() {
        try {
            editorScreen.dispose()
        } catch (e: Exception) {
            Gdx.app.error("MainEditor", "释放 editorScreen 时出错", e)
        }

        // Global UI resources (no Skin).
        try { TextureManager.dispose() } catch (_: Exception) {}
        try { EditorFontManager.dispose() } catch (_: Exception) {}

    }

}
