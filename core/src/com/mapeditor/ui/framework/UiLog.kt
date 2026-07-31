package com.mapeditor.ui.framework

import com.badlogic.gdx.Gdx

object UiLog {
    @JvmStatic
    var enabled: Boolean = false

    fun d(tag: String, msg: String) {
        if (!enabled) return
        if (Gdx.app != null) {
            Gdx.app.debug(tag, msg)
        }
    }

    inline fun d(tag: String, msg: () -> String) {
        if (!enabled) return
        d(tag, msg())
    }
}
