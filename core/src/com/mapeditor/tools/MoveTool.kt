package com.mapeditor.tools

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.core.EditorContext

/**
 * 移动工具实现
 */
class MoveTool(context: EditorContext) :
    AbstractTool("移动", null, context) {

    override fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        // 移动工具不处理触摸事件，让地图视图处理拖动和缩放
        return false
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        // 移动工具不处理拖动事件
        return false
    }

    override fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        // 移动工具不处理触摸抬起事件
        return false
    }

    override fun render(batch: Batch, parentAlpha: Float) {
        // 移动工具没有特殊的渲染内容
    }
    override fun onScroll(
        event: InputEvent,
        x: Float,
        y: Float,
        amountX: Float,
        amountY: Float
    ): Boolean {

        return false
    }

    override fun onLongPress(event: InputEvent?,x: Float, y: Float): Boolean {
        return false
    }

    override fun dispose() {

    }
}