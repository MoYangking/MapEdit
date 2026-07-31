package com.mapeditor.core.interfaces.renderer.map

import com.badlogic.gdx.graphics.Color

/**
 * 网格渲染器接口，负责网格的渲染
 */
interface IGridRenderer: IRenderer {
    var isVisible: Boolean  // 是否可见
    var color: Color  // 网格颜色
    var lineWidth: Float  // 线宽
}