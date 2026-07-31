package com.mapeditor.core.interfaces.renderer.map

import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.Texture
import com.mapeditor.core.interfaces.data.IMapData

/**
 * 地图渲染器接口，负责整个地图的渲染
 */
interface IMapRenderer: IRenderer {
    var mapData: IMapData  // 地图数据
    var layerRenderers: MutableList<ILayerRenderer>  // 图层渲染器列表
    var gridRenderer: IGridRenderer  // 网格渲染器
    var objectGroupRenderers: MutableList<IObjectGroupRenderer>  // 对象组渲染器列表

    /**
     * 添加图层渲染器
     */
    fun addLayerRenderer(renderer: ILayerRenderer)

    /**
     * 移除图层渲染器
     */
    fun removeLayerRenderer(index: Int)

    /**
     * 添加对象组渲染器
     */
    fun addObjectGroupRenderer(renderer: IObjectGroupRenderer)

    /**
     * 移除对象组渲染器
     */
    fun removeObjectGroupRenderer(index: Int)

    /**
     * 渲染整个地图到纹理
     */
    fun renderToTexture(scale: Float = 1f): Texture

    /**
     * 渲染整个地图到帧缓冲区
     */
    fun renderToFrameBuffer(scale: Float = 1f): FrameBuffer

    /**
     * 重新加载所有缓存
     */
    fun reloadAllCaches()

}