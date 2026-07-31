package com.mapeditor.core.interfaces.renderer.map

import com.badlogic.gdx.graphics.Color
import com.mapeditor.core.interfaces.data.IObjectGroupData

/**
 * 对象组渲染器接口，负责对象组的渲染
 */
interface IObjectGroupRenderer: IRenderer {
    var isVisible: Boolean  // 是否可见
    var color: Color  // 对象边框颜色
    var lineWidth: Float  // 线宽
    var objectGroupData: IObjectGroupData  // 对象组数据

    /**
     * 设置填充颜色
     */
    fun setFillColor(color: Color)

    /**
     * 获取填充颜色
     */
    fun getFillColor(): Color
}
