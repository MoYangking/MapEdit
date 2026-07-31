// 文件位置: com/mapeditor/ui/components/SelectionMenu.kt

package com.mapeditor.ui.components

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.mapeditor.event.Events
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

/**
 * 选择操作菜单，显示复制、剪切、粘贴等操作按钮
 */
class SelectionMenu : Table() {

    // 复制按钮
    private val copyButton = BaseImageButton(
        "复制", TextureManager["icon/copy.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.8f, EditorStyles.BUTTON_SMALL_HEIGHT * 0.8f, 0.6f
    )

    // 剪切按钮
    private val cutButton = BaseImageButton(
        "剪切", TextureManager["icon/cut.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.8f, EditorStyles.BUTTON_SMALL_HEIGHT * 0.8f, 0.6f
    )

    // 删除按钮
    private val deleteButton = BaseImageButton(
        "删除", TextureManager["icon/delete.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.8f, EditorStyles.BUTTON_SMALL_HEIGHT * 0.8f, 0.6f
    )

    // 取消按钮
    private val cancelButton = BaseImageButton(
        "取消", TextureManager["icon/cancel.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.8f, EditorStyles.BUTTON_SMALL_HEIGHT * 0.8f, 0.6f
    )

    init {
        // 设置背景色和透明度
        color = Color(1f, 1f, 1f, 0.9f)

        // 添加按钮到菜单
        add(copyButton).pad(5f)
        add(cutButton).pad(5f)
        row()
        add(deleteButton).pad(5f)
        add(cancelButton).pad(5f)

        // 设置按钮点击事件
        copyButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发复制事件
                Events.fire(UiEvent.SelectionToolEvent.StartPasteMode(false))
                hide()
            }
        })

        cutButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发剪切事件
                Events.fire(UiEvent.SelectionToolEvent.StartPasteMode(true))
                hide()
            }
        })

        deleteButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发删除事件
                Events.fire(UiEvent.SelectionToolEvent.DeleteSelection())
                hide()
            }
        })

        cancelButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发隐藏菜单事件
                Events.fire(UiEvent.SelectionToolEvent.HideSelectionMenu())
                hide()
            }
        })

        // 初始时隐藏菜单
        isVisible = false
    }

    /**
     * 显示菜单在指定位置
     */
    /**
     * 显示菜单在指定位置，确保在屏幕可见区域内
     */
    fun show(x: Float, y: Float) {
        // 计算合适的位置，确保菜单完全在屏幕内
        val screenWidth = Gdx.graphics.width
        val screenHeight = Gdx.graphics.height

        // 根据点击位置决定菜单弹出方向
        val showToRight = x < screenWidth / 2
        val showToBottom = y < screenHeight / 2

        var posX = if (showToRight) x + 10 else x - prefWidth - 10
        var posY = if (showToBottom) y + 10 else y - prefHeight - 10

        // 确保不超出屏幕边界
        if (posX < 10) posX = 10f
        if (posX + prefWidth > screenWidth - 10)
            posX = screenWidth - prefWidth - 10

        if (posY < 10) posY = 10f
        if (posY + prefHeight > screenHeight - 10)
            posY = screenHeight - prefHeight - 10

        setPosition(posX, posY)
        isVisible = true

        // 确保菜单显示在最上层
        setZIndex(1000)
        toFront()
    }

    /**
     * 隐藏菜单
     */
    fun hide() {
        isVisible = false
    }
}