package com.mapeditor.ui.components

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.ui.Widget
import com.mapeditor.core.EditorContext
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.tools.MoveTool
import com.mapeditor.tools.SymmetryTool
import com.mapeditor.ui.listeners.EditorInputListener

/**
 * 地图编辑器控件
 */
class MapEditorWidget(
    val context: EditorContext
) : Widget() {

    // 便捷属性，用于兼容现有代码
    val mapData: IMapData
        get() = context.mapData

    val mapCamera: OrthographicCamera
        get() = context.mapCamera

    // 输入监听器
    var listener = EditorInputListener(this, context)

    init {
        // 初始化工具
        val symmetryTool = SymmetryTool(context)
        context.currentTool = symmetryTool
        // 设置初始选中的瓦片ID
        context.selectedTileId = 1076

        // 添加输入监听器
        addListener(listener)
    }


    override fun draw(batch: Batch, parentAlpha: Float) {
        validate()

        // 使用上下文渲染地图和工具
        context.render(batch, parentAlpha)
    }

    override fun layout() {
        // 更新相机视口尺寸
        if (width > 0 && height > 0) {
            context.updateViewport(width, height)
        }
    }

    /**
     * 获取当前图层渲染器
     */
    fun getCurrentLayerRenderer() = context.getCurrentLayerRenderer()

    /**
     * 设置当前图层
     */
    fun setCurrentLayer(index: Int) = context.setCurrentLayer(index)

    /**
     * 添加新图层
     */
    fun addLayer(layer: com.mapeditor.core.models.map.LayerData) = context.addLayer(layer)

    /**
     * 移除图层
     */
    fun removeLayer(index: Int) = context.removeLayer(index)

    /**
     * 释放资源
     */
    fun dispose() = context.dispose()


}