package com.mapeditor.core.managers

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.interfaces.renderer.map.IMapRenderer
import com.mapeditor.core.interfaces.renderer.map.IObjectGroupRenderer
import com.mapeditor.core.interfaces.tool.ITool
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.core.models.map.ObjectGroupData
import com.mapeditor.render.map.DefaultLayerRenderer
import com.mapeditor.render.map.DefaultMapRenderer
import com.mapeditor.render.map.ObjectGroupRenderer

/**
 * 渲染管理器，负责地图和相关组件的渲染
 */
class RenderingManager(
    private val mapCamera: OrthographicCamera,
    private val mapData: IMapData
) {
    // 地图渲染器
    val mapRenderer: IMapRenderer = DefaultMapRenderer(mapCamera, mapData)

    // 获取图层渲染器列表
    val layerRenderers: List<ILayerRenderer>
        get() = mapRenderer.layerRenderers

    // 获取对象组渲染器列表
    val objectGroupRenderers: List<IObjectGroupRenderer>
        get() = mapRenderer.objectGroupRenderers

    /**
     * 渲染地图和工具
     */
    fun render(batch: Batch, parentAlpha: Float) {
        mapRenderer.render(batch, parentAlpha)
    }

    /**
     * 添加图层渲染器
     */
    fun addLayerRenderer(layerRenderer: ILayerRenderer) {
        mapRenderer.addLayerRenderer(layerRenderer)
    }

    /**
     * 移除图层渲染器
     */
    fun removeLayerRenderer(index: Int) {
        mapRenderer.removeLayerRenderer(index)
    }

    /**
     * 重新排序图层渲染器（保持同一实例，避免重建缓存）。
     */
    fun moveLayerRenderer(fromIndex: Int, toIndex: Int) {
        val list = mapRenderer.layerRenderers
        if (fromIndex == toIndex) return
        if (fromIndex !in 0 until list.size) return
        if (toIndex !in 0 until list.size) return

        val renderer = list.removeAt(fromIndex)
        list.add(toIndex, renderer)
    }

    /**
     * 添加对象组渲染器
     */
    fun addObjectGroupRenderer(objectGroupRenderer: IObjectGroupRenderer) {
        mapRenderer.addObjectGroupRenderer(objectGroupRenderer)
    }

    /**
     * 移除对象组渲染器
     */
    fun removeObjectGroupRenderer(index: Int) {
        mapRenderer.removeObjectGroupRenderer(index)
    }

    /**
     * 创建图层渲染器
     */
    fun createLayerRenderer(layer: LayerData): ILayerRenderer {
        return DefaultLayerRenderer(mapCamera, mapData, layer)
    }

    /**
     * 创建对象组渲染器
     */
    fun createObjectGroupRenderer(objectGroup: ObjectGroupData): IObjectGroupRenderer {
        return ObjectGroupRenderer(mapCamera, mapData, objectGroup)
    }

    /**
     * 释放资源
     */
    fun dispose() {
        mapRenderer.dispose()
    }
}
