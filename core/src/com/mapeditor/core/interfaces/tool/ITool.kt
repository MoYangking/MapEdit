package com.mapeditor.core.interfaces.tool

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.utils.Disposable

/**
 * 工具接口，定义编辑工具的基本行为
 */
interface ITool: Disposable {
    var name: String  // 工具名称
    var icon: Texture?  // 工具图标
    var allowMapDragging: Boolean   // 是否允许地图拖动
    var allowMapZooming: Boolean  // 是否允许地图缩放

    /**
     * 触摸按下事件
     */
    fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean

    /**
     * 触摸拖动事件
     */
    fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean

    /**
     * 触摸抬起事件
     */
    fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean

    /**
     * 渲染工具视觉效果
     */
    fun render(batch: Batch, parentAlpha: Float)

    /**
     * 激活工具
     */
    fun activate()

    /**
     * 停用工具
     */
    fun deactivate()

    /**
     * 滚动事件
     */
    fun onScroll(event: InputEvent, x: Float, y: Float, amountX: Float, amountY: Float): Boolean

    /**
     * 长按事件
     */
    fun onLongPress(event: InputEvent?, x: Float, y: Float): Boolean

}