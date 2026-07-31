// 文件位置: com/mapeditor/ui/components/PasteConfirmMenu.kt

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
 * 粘贴确认菜单，显示确认和取消按钮
 */
class PasteConfirmMenu : Table() {

    // 确认按钮
    private val confirmButton = BaseImageButton(
        "粘贴", TextureManager["icon/copy.png"],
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
        add(confirmButton).pad(5f)
        add(cancelButton).pad(5f)

        // 设置按钮点击事件
        confirmButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发确认粘贴事件
                Events.fire(UiEvent.SelectionToolEvent.ConfirmPaste())
                hide()
            }
        })

        cancelButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 触发取消粘贴事件
                Events.fire(UiEvent.SelectionToolEvent.CancelPaste())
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

        // 确保菜单在右边界内
        var adjustedX = x
        if (x + width > screenWidth) {
            adjustedX = screenWidth - width - 10  // 减去10像素的边距
        }

        // 确保菜单在左边界内
        if (adjustedX < 10) {
            adjustedX = 10f
        }

        // 确保菜单在底部边界内
        var adjustedY = y
        if (y + height > screenHeight) {
            adjustedY = screenHeight - height - 10  // 减去10像素的边距
        }

        // 确保菜单在顶部边界内
        if (adjustedY < 10) {
            adjustedY = 10f
        }

        // 设置调整后的位置
        setPosition(adjustedX, adjustedY)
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