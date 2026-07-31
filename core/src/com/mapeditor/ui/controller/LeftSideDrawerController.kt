package com.mapeditor.ui.controller

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.EditorScreen
import com.mapeditor.TileSelectorScreen
import com.mapeditor.core.EditorContext
import com.mapeditor.event.Events
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.framework.UiLog
import com.mapeditor.ui.panels.LeftSideDrawer
import com.mapeditor.ui.themes.EditorMetrics
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Disposable

class LeftSideDrawerController(private val view: LeftSideDrawer, val context: EditorContext) : Disposable {
    init {
        view.onTilesetClicked = { tileset ->
            // 关闭侧滑栏
            view.slidePanelContainer.close()

            // 跳转到瓦片选择 Screen
            val gameInstance = EditorScreen.game
            gameInstance.setScreen(
                TileSelectorScreen(
                    gameInstance,
                    tileset,
                    onTileSelected = { tileId ->
                        // 通过事件通知 LeftToolbar 更新当前选择
                        Events.fire(UiEvent.ChangeSelectTiledId(tileId))
                    },
                    mapData = context.mapData
                )
            )
        }

        buildTilesetList()
        updateTilesetButtons()

        // 返回按钮点击事件
        view.backButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发切换左侧面板事件
                Events.fire(UiEvent.PanelEvent.ToggleLeftPanel())
            }
        })
    }

    fun updateTilesetButtons() {
        view.resizeToolbar()

        val screenH = Gdx.graphics.height.toFloat()

        val buttonHeight = screenH * 1f / 3f * 0.8f

        // itemHeight 用于列表布局/虚拟化的“行高步进”，包含旧实现中的 space(10f) 视觉间距
        view.tilesetList.setItemHeight(buttonHeight)
        view.tilesetList.setItemSpacing(EditorMetrics.spacing)
        view.tilesetList.refresh()

        view.invalidateHierarchy()
    }

    private fun buildTilesetList() {
        val tilesets = context.mapData.tileSets.mapNotNull { tileset ->
            val name = tileset.name
            val texture = tileset.image?.texture
            if (name == null) return@mapNotNull null
            if (texture == null) {
                UiLog.d("LeftSideDrawerController", "Tileset 图片为空: $name")
                return@mapNotNull null
            }
            tileset
        }

        view.tilesetList.setData(tilesets)
    }

    override fun dispose() {
        view.onTilesetClicked = null
    }
}
