package com.mapeditor.core.managers

import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 图层管理器，负责管理地图图层
 */
class LayerManager(
    private val mapData: IMapData,
    private val renderingManager: RenderingManager
) {
    // 当前选中的图层索引
    var currentLayerIndex = 0
        private set

    /**
     * 初始化图层渲染器
     */
    fun initializeLayers() {
        for (i in 0 until mapData.layers.size) {
            val layerRenderer = renderingManager.createLayerRenderer(mapData.layers[i])
            renderingManager.addLayerRenderer(layerRenderer)
        }
    }

    /**
     * 获取当前图层渲染器
     */
    fun getCurrentLayerRenderer(): ILayerRenderer {
        return renderingManager.layerRenderers[currentLayerIndex]
    }

    /**
     * 设置当前图层
     */
    fun setCurrentLayer(index: Int) {
        if (index >= 0 && index < renderingManager.layerRenderers.size) {
            currentLayerIndex = index
            Events.fire(MapEvent.LayerChanged(index))
        }
    }

    /**
     * 添加新图层
     */
    fun addLayer(layer: LayerData) {
        mapData.addLayer(layer)
        val layerRenderer = renderingManager.createLayerRenderer(layer)
        renderingManager.addLayerRenderer(layerRenderer)

        Events.fire(MapEvent.LayerAdded(renderingManager.layerRenderers.size - 1))
    }

    /**
     * 移除图层
     */
    fun removeLayer(index: Int) {
        if (index >= 0 && index < renderingManager.layerRenderers.size) {
            mapData.removeLayer(index)
            renderingManager.removeLayerRenderer(index)

            if (currentLayerIndex >= renderingManager.layerRenderers.size) {
                currentLayerIndex = renderingManager.layerRenderers.size - 1
            }

            Events.fire(MapEvent.LayerRemoved(index))
        }
    }

    /**
     * 移动图层位置（用于拖拽排序），同时更新 mapData 与渲染器顺序。
     */
    fun moveLayer(fromIndex: Int, toIndex: Int) {
        val size = renderingManager.layerRenderers.size
        if (fromIndex == toIndex) return
        if (fromIndex !in 0 until size) return
        if (toIndex !in 0 until size) return

        // 1) 更新 mapData
        val layer = mapData.layers.removeAt(fromIndex)
        mapData.layers.add(toIndex, layer)

        // 2) 更新渲染器顺序
        renderingManager.moveLayerRenderer(fromIndex, toIndex)

        // 3) 更新当前选中索引（保持选中的是同一图层）
        currentLayerIndex = adjustIndex(currentLayerIndex, fromIndex, toIndex)

        Events.fire(MapEvent.LayerReordered(fromIndex, toIndex))
        Events.fire(MapEvent.LayerChanged(currentLayerIndex))
    }

    private fun adjustIndex(current: Int, from: Int, to: Int): Int {
        if (current == from) return to

        return if (from < to) {
            // from -> to (down): items in (from, to] shift up by 1
            if (current in (from + 1)..to) current - 1 else current
        } else {
            // from -> to (up): items in [to, from) shift down by 1
            if (current in to until from) current + 1 else current
        }
    }
}
