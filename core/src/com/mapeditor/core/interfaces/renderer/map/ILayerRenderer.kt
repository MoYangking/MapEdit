package com.mapeditor.core.interfaces.renderer.map

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.mapeditor.core.interfaces.cache.ICacheManager
import com.mapeditor.core.interfaces.data.ILayerData

/**
 * 图层渲染器接口，负责单个图层的渲染
 */
interface ILayerRenderer: IRenderer {
    val layerData: ILayerData  // 图层数据
    val cacheManager: ICacheManager  // 缓存管理器


    /**
     * 更新单个瓦片
     */
    fun updateTile(x: Int, y: Int, tileId: Int)

    /**
     * 批量更新瓦片
     */
    fun updateTiles(tiles: List<Triple<Int, Int, Int>>)

    /**
     * 重新加载缓存
     */
    fun reloadCache()


    /**
     * 渲染整个地图到纹理
     */
    fun renderToTexture(scale: Float = 1f): Texture

    /**
     * 渲染整个地图到帧缓冲区
     */
    fun renderToFrameBuffer(scale: Float = 1f): FrameBuffer

}
